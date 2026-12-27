package de.sambalmueslie.openevent.core.module.group.booking.activity

import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.activity.ActivitySourceStorage
import de.sambalmueslie.openevent.core.platform.activity.ActivityTypeStorage
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.db.ActivitySubscriberRelationService
import de.sambalmueslie.openevent.core.platform.activity.handler.BaseActivityHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
class RoomBookingActivityHandler(
    private val bookingService: RoomBookingCrudService,
    private val seriesService: RoomBookingSeriesCrudService,
    private val accessService: RoomAccessService,
    private val roomService: RoomCrudService,
    service: ActivityCrudService,
    typeStorage: ActivityTypeStorage,
    sourceStorage: ActivitySourceStorage,
    subscriberService: ActivitySubscriberRelationService,
) : BaseActivityHandler(service, typeStorage, sourceStorage, subscriberService, logger) {

    companion object {
        private val logger = LoggerFactory.getLogger(RoomBookingActivityHandler::class.java)
        private const val SOURCE = "room"
        private const val TYPE_REQUESTED = "room.booking.requested"
        private const val TYPE_CONFIRMED = "room.booking.confirmed"
        private const val TYPE_REJECTED = "room.booking.rejected"
        private const val TYPE_EXPIRED = "room.booking.expired"
        private const val TYPE_CANCELED = "room.booking.canceled"
        private const val MAX_TITLE_LENGTH = 255
    }

    override fun getSourceKey(): String = SOURCE

    override fun getTypes(): Set<String> = setOf(TYPE_REQUESTED, TYPE_CONFIRMED, TYPE_REJECTED, TYPE_EXPIRED, TYPE_CANCELED)

    override fun registerListener() {
        bookingService.register(object : RoomBookingChangeListener {
            override fun handleCreated(actor: Account, obj: RoomBooking) = requested(actor, listOf(obj))
            override fun handleConfirmed(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), TYPE_CONFIRMED)
            override fun handleRejected(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), TYPE_REJECTED)
            override fun handleExpired(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), TYPE_EXPIRED)
            override fun handleCanceled(actor: Account, booking: RoomBooking) = decided(actor, listOf(booking), TYPE_CANCELED)
        })
        seriesService.register(object : RoomBookingSeriesChangeListener {
            override fun handleCreated(actor: Account, obj: RoomBookingSeries) = requested(actor, seriesService.getBookings(obj))
            override fun handleConfirmed(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, TYPE_CONFIRMED)
            override fun handleRejected(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, TYPE_REJECTED)
            override fun handleExpired(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, TYPE_EXPIRED)
            override fun handleCanceled(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) = decided(actor, bookings, TYPE_CANCELED)
        })
    }

    private fun requested(actor: Account, bookings: List<RoomBooking>) {
        val booking = bookings.firstOrNull { it.status == RoomBookingStatus.REQUESTED } ?: return
        val room = roomService.get(booking.roomId) ?: return
        report(actor, booking, room, TYPE_REQUESTED, accessService.getManagers(room).map { it.id }.toSet())
    }

    private fun decided(actor: Account, bookings: List<RoomBooking>, type: String) {
        val booking = bookings.firstOrNull() ?: return
        val room = roomService.get(booking.roomId) ?: return
        report(actor, booking, room, type, setOf(booking.accountId))
    }

    private fun report(actor: Account, booking: RoomBooking, room: Room, type: String, recipientIds: Set<Long>) {
        val title = "${room.name} - ${booking.title}".take(MAX_TITLE_LENGTH)
        val activity = create(actor, ActivityChangeRequest(title, room.id), type) ?: return
        notify(actor, activity, recipientIds)
    }
}
