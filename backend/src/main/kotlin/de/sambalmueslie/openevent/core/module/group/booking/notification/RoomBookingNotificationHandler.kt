package de.sambalmueslie.openevent.core.module.group.booking.notification

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingRuleService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.approval.RoomBookingApprovalService
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import jakarta.inject.Singleton
import de.sambalmueslie.openevent.forEachWithTryCatch
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class RoomBookingNotificationHandler(
    bookingService: RoomBookingCrudService,
    seriesService: RoomBookingSeriesCrudService,
    private val accessService: RoomAccessService,
    private val roomService: RoomCrudService,
    private val siteService: SiteCrudService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    private val ruleService: RoomBookingRuleService,
    private val approvalService: RoomBookingApprovalService,
    private val service: NotificationService,
) : NotificationHandler {

    companion object {
        const val KEY_ROOM_BOOKING_REQUESTED = "room.booking.requested"
        const val KEY_ROOM_BOOKING_CONFIRMED = "room.booking.confirmed"
        const val KEY_ROOM_BOOKING_REJECTED = "room.booking.rejected"
        const val KEY_ROOM_BOOKING_EXPIRED = "room.booking.expired"
        const val KEY_ROOM_BOOKING_CANCELED = "room.booking.canceled"
        private val dateFormatter = DateTimeFormatter.ofPattern("EEE, d. MMM yyyy, HH:mm", Locale.GERMAN)
        private val dayFormatter = DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", Locale.GERMAN)
        private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }

    init {
        bookingService.register(object : RoomBookingChangeListener {
            override fun handleCreated(actor: Account, obj: RoomBooking) = requested(actor, listOf(obj))
            override fun handleConfirmed(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), RoomBookingStatus.CONFIRMED)
            override fun handleRejected(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), RoomBookingStatus.REJECTED)
            override fun handleExpired(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), RoomBookingStatus.EXPIRED)
            override fun handleCanceled(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), RoomBookingStatus.CANCELED)
        })
        seriesService.register(object : RoomBookingSeriesChangeListener {
            override fun handleCreated(actor: Account, obj: RoomBookingSeries) = requested(actor, seriesService.getBookings(obj))
            override fun handleConfirmed(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, RoomBookingStatus.CONFIRMED)
            override fun handleRejected(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, RoomBookingStatus.REJECTED)
            override fun handleExpired(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, RoomBookingStatus.EXPIRED)
            override fun handleCanceled(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, RoomBookingStatus.CANCELED)
        })
    }

    override fun getName(): String = RoomBookingNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_ROOM_BOOKING_REQUESTED, "Room booking requested", ""),
            NotificationTypeChangeRequest(KEY_ROOM_BOOKING_CONFIRMED, "Room booking confirmed", ""),
            NotificationTypeChangeRequest(KEY_ROOM_BOOKING_REJECTED, "Room booking rejected", ""),
            NotificationTypeChangeRequest(KEY_ROOM_BOOKING_EXPIRED, "Room booking expired", ""),
            NotificationTypeChangeRequest(KEY_ROOM_BOOKING_CANCELED, "Room booking canceled", ""),
        )
    }

    private fun requested(actor: Account, bookings: List<RoomBooking>) {
        val open = bookings.filter { it.status == RoomBookingStatus.REQUESTED }
        val content = createContent(accountService.getInfo(actor), open) ?: return
        service.process(NotificationEvent(KEY_ROOM_BOOKING_REQUESTED, actor, content), emptyList())
        accessService.getManagers(content.room).filter { it.id != actor.id }.forEachWithTryCatch {
            val personal = content.copy(link = approvalService.createLink(open.first(), it))
            service.processPersonal(NotificationEvent(KEY_ROOM_BOOKING_REQUESTED, actor, personal), accountService.getInfo(it))
        }
    }

    private fun decided(actor: Account, bookings: List<RoomBooking>, status: RoomBookingStatus) {
        val (matching, others) = bookings.partition { it.status == status }
        val accountId = matching.firstOrNull()?.accountId?.takeIf { it != actor.id } ?: return
        val recipient = accountService.get(accountId)?.let { accountService.getInfo(it) } ?: return
        val content = createContent(recipient, matching, others.filter { it.status == RoomBookingStatus.REJECTED }) ?: return
        val key = when (status) {
            RoomBookingStatus.CONFIRMED -> KEY_ROOM_BOOKING_CONFIRMED
            RoomBookingStatus.EXPIRED -> KEY_ROOM_BOOKING_EXPIRED
            RoomBookingStatus.CANCELED -> KEY_ROOM_BOOKING_CANCELED
            else -> KEY_ROOM_BOOKING_REJECTED
        }
        service.process(NotificationEvent(key, actor, content), listOf(recipient))
    }

    private fun createContent(account: AccountInfo, bookings: List<RoomBooking>, occupied: List<RoomBooking> = emptyList()): RoomBookingContent? {
        val booking = bookings.firstOrNull() ?: return null
        val room = roomService.get(booking.roomId) ?: return null
        val site = siteService.get(room.siteId) ?: return null
        val group = groupService.get(booking.groupId) ?: return null
        val expires = ruleService.getExpires(booking).format(dayFormatter)
        return RoomBookingContent(room, site, group, account.getTitle(), booking.title, booking.reason, bookings.map { format(it) }, occupied.map { format(it) }, expires)
    }

    private fun format(booking: RoomBooking): String {
        val formatter = if (booking.start.toLocalDate() == booking.finish.toLocalDate()) timeFormatter else dateFormatter
        return "${booking.start.format(dateFormatter)} – ${booking.finish.format(formatter)}"
    }
}
