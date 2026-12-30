package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentRoomService
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentService
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.kids.KidsServiceService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupAppointmentGuardService(
    private val service: GroupAppointmentService,
    private val appointmentService: AppointmentCrudService,
    private val appointmentRoomService: GroupAppointmentRoomService,
    private val kidsService: KidsServiceService,
    private val groupService: GroupCrudService,
    private val accessService: GroupAccessService,
    private val roomService: RoomCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private val logger = audit.getLogger("APP Group Appointment API")

    fun getAppointments(auth: Authentication, id: Long): List<GroupAppointmentInfo>? {
        val (group, account) = getReadable(auth, id) ?: return null
        val appointments = service.getUpcoming(group)
        val planned = kidsService.getAppointmentIds(appointments.map { it.appointment.id }.toSet())
        return getInfo(account, group, appointments.filter { it.appointment.id !in planned })
    }

    fun getAnswers(auth: Authentication, id: Long, appointmentId: Long): List<GroupAppointmentAnswerInfo>? {
        val (group, _) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        return appointmentService.getInvitations(appointment.appointment)
            .mapNotNull { invitation -> getAccountInfo(invitation.accountId)?.let { GroupAppointmentAnswerInfo(it, invitation.answer, invitation.answered) } }
            .sortedBy { it.account.getTitle().lowercase() }
    }

    fun create(auth: Authentication, id: Long, request: GroupAppointmentChangeRequest): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val result = logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_ADDED, id.toString(), request) { service.create(account, group, request) }
        return result?.let { getInfo(account, group, it) }
    }

    fun update(auth: Authentication, id: Long, appointmentId: Long, request: GroupAppointmentChangeRequest): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        val result = logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_CHANGED, appointmentId.toString(), request) { service.update(account, group, appointment, request) }
        return result?.let { getInfo(account, group, it) }
    }

    fun cancel(auth: Authentication, id: Long, appointmentId: Long): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        val result = logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_CANCELED, appointmentId.toString()) { service.cancel(account, appointment) }
        return result?.let { getInfo(account, group, it) }
    }

    fun askOpen(auth: Authentication, id: Long, appointmentId: Long): GroupAppointmentInfo? {
        val (group, account) = getManaged(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_REMINDED, appointmentId.toString()) { appointmentService.ask(account, appointmentId) }
        return getInfo(account, group, appointment)
    }

    fun answer(auth: Authentication, id: Long, appointmentId: Long, request: AppointmentAnswerRequest): GroupAppointmentInfo? {
        val (group, account) = getReadable(auth, id) ?: return null
        val appointment = service.get(group, appointmentId) ?: return null
        logger.traceAction(auth, AuditAction.GROUP_APPOINTMENT_ANSWERED, appointmentId.toString(), request) { appointmentService.answer(account, appointmentId, request) } ?: return null
        return getInfo(account, group, appointment)
    }

    private fun getInfo(account: Account, group: Group, appointment: GroupAppointment): GroupAppointmentInfo? {
        return getInfo(account, group, listOf(appointment)).firstOrNull()
    }

    private fun getInfo(account: Account, group: Group, appointments: List<GroupAppointment>): List<GroupAppointmentInfo> {
        val canManage = accessService.canInvite(account, group)
        val invitations = appointmentService.getInvitations(appointments.map { it.appointment })
        return appointments.mapNotNull { getInfo(account, it, invitations[it.appointment.id].orEmpty(), canManage) }
    }

    private fun getInfo(account: Account, value: GroupAppointment, invitations: List<AppointmentInvitation>, canManage: Boolean): GroupAppointmentInfo? {
        val own = invitations.find { it.accountId == account.id }
        if (own == null && !canManage) return null
        val appointment = value.appointment
        val open = appointmentService.isOpen(appointment)
        return GroupAppointmentInfo(
            appointment.id,
            value.groupId,
            appointment.title,
            appointment.message,
            appointment.start,
            appointment.finish,
            appointment.location,
            getRoom(value),
            appointment.needed,
            appointment.respondUntil,
            appointment.maybeAllowed,
            appointment.askAgain,
            appointment.reminder,
            appointment.status,
            getAccountInfo(appointment.accountId),
            value.allMembers,
            invitations.count { it.answer == AppointmentAnswer.YES },
            invitations.count { it.answer == AppointmentAnswer.MAYBE },
            invitations.count { it.answer == AppointmentAnswer.NO },
            invitations.count { it.answer == AppointmentAnswer.OPEN },
            if (canManage && open) appointmentService.getAskable(invitations).count { it.accountId != account.id } else 0,
            own?.answer,
            own?.reminder,
            own != null && open,
            canManage && open,
        )
    }

    private fun getRoom(appointment: GroupAppointment): GroupAppointmentRoomInfo? {
        val booking = appointmentRoomService.get(appointment) ?: return null
        return roomService.get(booking.roomId)?.let { GroupAppointmentRoomInfo(it.id, it.name, it.label, booking.id, booking.status) }
    }

    private fun getAccountInfo(accountId: Long): AccountInfo? {
        return accountService.getById(accountId)?.let { accountService.getInfo(it).copy(email = "") }
    }

    private fun getReadable(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = groupService.get(id) ?: return null
        val account = accountService.find(auth)
        return if (accessService.isReadable(account, group, canReadAll(auth))) Pair(group, account) else null
    }

    private fun getManaged(auth: Authentication, id: Long): Pair<Group, Account>? {
        val (group, account) = getReadable(auth, id) ?: return null
        if (!accessService.canInvite(account, group)) throw IllegalAccessException("You are not allowed to manage the appointments of group $id")
        return Pair(group, account)
    }

    private fun canReadAll(auth: Authentication) = PERMISSION_READ in auth.getRealmRoles()
}
