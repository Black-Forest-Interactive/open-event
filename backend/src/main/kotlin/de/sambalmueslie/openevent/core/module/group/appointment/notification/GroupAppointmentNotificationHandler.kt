package de.sambalmueslie.openevent.core.module.group.appointment.notification

import de.sambalmueslie.openevent.core.base.appointment.AppointmentChangeListener
import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentRoomService
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.db.GroupAppointmentRelationService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class GroupAppointmentNotificationHandler(
    private val appointmentService: AppointmentCrudService,
    private val relationService: GroupAppointmentRelationService,
    private val appointmentRoomService: GroupAppointmentRoomService,
    private val roomService: RoomCrudService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
    private val service: NotificationService,
) : NotificationHandler, AppointmentChangeListener {

    companion object {
        const val KEY_APPOINTMENT_INVITED = "group.appointment.invited"
        const val KEY_APPOINTMENT_MOVED = "group.appointment.moved"
        const val KEY_APPOINTMENT_CANCELED = "group.appointment.canceled"
        const val KEY_APPOINTMENT_ASKED = "group.appointment.asked"
        const val KEY_APPOINTMENT_REMINDER = "group.appointment.reminder"
        private val ACTIVE_BOOKINGS = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
        private val dateFormatter = DateTimeFormatter.ofPattern("EEE, d. MMM yyyy, HH:mm", Locale.GERMAN)
        private val dayFormatter = DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", Locale.GERMAN)
        private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }

    init {
        appointmentService.register(this)
    }

    override fun getName(): String = GroupAppointmentNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_APPOINTMENT_INVITED, "Group appointment invitation", ""),
            NotificationTypeChangeRequest(KEY_APPOINTMENT_MOVED, "Group appointment moved", ""),
            NotificationTypeChangeRequest(KEY_APPOINTMENT_CANCELED, "Group appointment canceled", ""),
            NotificationTypeChangeRequest(KEY_APPOINTMENT_ASKED, "Group appointment answer missing", ""),
            NotificationTypeChangeRequest(KEY_APPOINTMENT_REMINDER, "Group appointment reminder", ""),
        )
    }

    override fun handleInvited(actor: Account, appointment: Appointment, accountIds: Set<Long>) {
        send(actor, appointment, KEY_APPOINTMENT_INVITED, accountIds)
    }

    override fun handleMoved(actor: Account, appointment: Appointment) {
        send(actor, appointment, KEY_APPOINTMENT_MOVED, appointmentService.getInvitations(appointment).map { it.accountId }.toSet())
    }

    override fun handleCanceled(actor: Account, appointment: Appointment) {
        val invitations = appointmentService.getInvitations(appointment).filter { it.answer != AppointmentAnswer.NO }
        send(actor, appointment, KEY_APPOINTMENT_CANCELED, invitations.map { it.accountId }.toSet())
    }

    override fun handleAsked(actor: Account, appointment: Appointment, accountIds: Set<Long>) {
        send(actor, appointment, KEY_APPOINTMENT_ASKED, accountIds)
    }

    override fun handleReminded(actor: Account, appointment: Appointment, accountIds: Set<Long>) {
        send(actor, appointment, KEY_APPOINTMENT_REMINDER, accountIds)
    }

    private fun send(actor: Account, appointment: Appointment, key: String, accountIds: Set<Long>) {
        val relation = relationService.get(appointment) ?: return
        val group = groupService.get(relation.groupId) ?: return
        if (group.status != GroupStatus.ACTIVE && key != KEY_APPOINTMENT_CANCELED) return
        val recipients = accountIds.filter { it != actor.id }.mapNotNull { accountService.get(it) }.map { accountService.getInfo(it) }
        if (recipients.isEmpty()) return
        service.process(NotificationEvent(key, actor, createContent(relation, group)), recipients)
    }

    private fun createContent(relation: GroupAppointment, group: Group): GroupAppointmentContent {
        val appointment = relation.appointment
        val name = accountService.get(appointment.accountId)?.let { accountService.getInfo(it).getTitle() } ?: ""
        val respondUntil = appointment.respondUntil?.format(dayFormatter) ?: ""
        return GroupAppointmentContent(appointment, group, name, formatDate(appointment), getPlace(relation), respondUntil, getLink(group))
    }

    private fun formatDate(appointment: Appointment): String {
        val formatter = if (appointment.start.toLocalDate() == appointment.finish.toLocalDate()) timeFormatter else dateFormatter
        return "${appointment.start.format(dateFormatter)} – ${appointment.finish.format(formatter)}"
    }

    private fun getPlace(relation: GroupAppointment): String {
        val room = appointmentRoomService.get(relation)?.takeIf { it.status in ACTIVE_BOOKINGS }?.let { roomService.get(it.roomId) }
        return listOfNotNull(room?.name, room?.label, relation.appointment.location).filter { it.isNotBlank() }.joinToString(", ")
    }

    private fun getLink(group: Group): String {
        val url = settingsService.getPortalUrl()
        if (url.isBlank()) return ""
        return UriBuilder.of(url).path(if (group.type == GroupType.HOME) "group" else "team").path("details").path(group.id.toString()).toString()
    }
}
