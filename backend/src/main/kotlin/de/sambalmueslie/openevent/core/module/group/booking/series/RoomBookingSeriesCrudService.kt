package de.sambalmueslie.openevent.core.module.group.booking.series

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingRuleService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.db.RoomBookingStorage
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingOccurrence
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.series.db.RoomBookingSeriesStorage
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton

@Singleton
class RoomBookingSeriesCrudService(
    private val storage: RoomBookingSeriesStorage,
    private val bookingStorage: RoomBookingStorage,
    private val bookingService: RoomBookingCrudService,
    private val ruleService: RoomBookingRuleService,
    private val scheduleService: ScheduleCrudService,
    private val timeProvider: TimeProvider,
) : BaseCrudService<Long, RoomBookingSeries, RoomBookingSeriesChangeRequest, RoomBookingSeriesChangeListener>(storage) {

    companion object {
        private const val MAX_YEARS = 1L
        private const val MAX_OCCURRENCES = 54
        private val OPEN = setOf(RoomBookingStatus.REQUESTED)
        private val CANCELABLE = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
    }

    fun getBookings(series: RoomBookingSeries): List<RoomBooking> {
        return bookingStorage.get(series)
    }

    fun preview(room: Room, request: RoomBookingSeriesChangeRequest): List<RoomBookingOccurrence> {
        isValid(request)
        return getOccurrences(request).map { RoomBookingOccurrence(it.start, it.finish, !bookingStorage.isOccupied(room.id, it.start, it.finish)) }
    }

    fun create(actor: Account, room: Room, group: Group, request: RoomBookingSeriesChangeRequest): RoomBookingSeries {
        isValid(request)
        ruleService.checkBookable(actor, room, group)
        val status = if (room.confirmationRequired) RoomBookingStatus.REQUESTED else RoomBookingStatus.CONFIRMED
        val result = ruleService.withLock(room.id) {
            val available = getOccurrences(request).filter { !bookingStorage.isOccupied(room.id, it.start, it.finish) }
            if (available.isEmpty()) throw InvalidRequestException("Room ${room.id} is already booked on all dates")
            val schedule = scheduleService.create(actor, ScheduleChangeRequest(request.start, request.finish, request.frequency), emptyMap())
            val series = storage.create(request, room, group, actor, schedule)
            available.forEach { bookingStorage.create(RoomBookingChangeRequest(request.title, it.start, it.finish), room, group, actor, status, series) }
            series
        }
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: RoomBookingSeriesChangeRequest): RoomBookingSeries {
        throw InvalidRequestException("Booking series cannot be changed")
    }

    fun confirm(actor: Account, series: RoomBookingSeries): List<RoomBooking> {
        ruleService.checkManager(actor, series.roomId)
        val result = changeBookings(actor, series) { bookings ->
            val (occupied, available) = bookings.filter { it.status in OPEN }.partition { bookingStorage.isOccupied(it.roomId, it.start, it.finish) }
            if (available.isEmpty()) throw InvalidRequestException("Series ${series.id} has no open booking on a free date")
            occupied.forEach { bookingStorage.updateStatus(it.id, OPEN, RoomBookingStatus.REJECTED) }
            available.forEach { bookingStorage.updateStatus(it.id, OPEN, RoomBookingStatus.CONFIRMED) }
        }
        notify { it.handleConfirmed(actor, series, result) }
        return result
    }

    fun reject(actor: Account, series: RoomBookingSeries, reason: String): List<RoomBooking> {
        ruleService.checkManager(actor, series.roomId)
        ruleService.checkReason(reason)
        val result = changeBookings(actor, series) { bookings ->
            val open = bookings.filter { it.status in OPEN }
            if (open.isEmpty()) throw InvalidRequestException("Series ${series.id} has no open booking")
            open.forEach { bookingStorage.updateStatus(it.id, OPEN, RoomBookingStatus.REJECTED, reason) }
        }
        notify { it.handleRejected(actor, series, result) }
        return result
    }

    fun expire(actor: Account, series: RoomBookingSeries): List<RoomBooking> {
        val result = changeBookings(actor, series) { bookings ->
            val open = bookings.filter { it.status in OPEN }
            if (open.isEmpty()) throw InvalidRequestException("Series ${series.id} has no open booking")
            open.forEach { bookingStorage.updateStatus(it.id, OPEN, RoomBookingStatus.EXPIRED) }
        }
        notify { it.handleExpired(actor, series, result) }
        return result
    }

    fun cancel(actor: Account, series: RoomBookingSeries): List<RoomBooking> {
        if (series.accountId != actor.id) ruleService.checkManager(actor, series.roomId)
        var canceledIds = emptySet<Long>()
        val result = changeBookings(actor, series) { bookings ->
            val now = timeProvider.now()
            val upcoming = bookings.filter { it.status in CANCELABLE && it.start.isAfter(now) }
            if (upcoming.isEmpty()) throw InvalidRequestException("Series ${series.id} has no upcoming booking")
            canceledIds = upcoming.map { it.id }.toSet()
            upcoming.forEach { bookingStorage.updateStatus(it.id, CANCELABLE, RoomBookingStatus.CANCELED) }
        }
        notify { it.handleCanceled(actor, series, result.filter { booking -> booking.id in canceledIds }) }
        return result
    }

    private fun changeBookings(actor: Account, series: RoomBookingSeries, change: (List<RoomBooking>) -> Unit): List<RoomBooking> {
        val result = ruleService.withLock(series.roomId) {
            change(bookingStorage.get(series))
            bookingStorage.get(series)
        }
        notifyUpdated(actor, series)
        return result
    }

    override fun delete(actor: Account, id: Long): RoomBookingSeries? {
        val result = super.delete(actor, id) ?: return null
        bookingStorage.resetCache()
        scheduleService.delete(actor, result.scheduleId)
        return result
    }

    private fun getOccurrences(request: RoomBookingSeriesChangeRequest): List<ScheduleOccurrence> {
        return scheduleService.getNext(Schedule(0, request.start, request.finish, request.frequency), request.start, MAX_OCCURRENCES)
            .takeWhile { !it.start.toLocalDate().isAfter(request.validUntil) }
    }

    override fun isValid(request: RoomBookingSeriesChangeRequest) {
        bookingService.isValid(RoomBookingChangeRequest(request.title, request.start, request.finish))
        val first = request.start.toLocalDate()
        if (request.validUntil.isBefore(first)) throw InvalidRequestException("Series must not end before its first date")
        if (request.validUntil.isAfter(first.plusYears(MAX_YEARS))) throw InvalidRequestException("Series must not be longer than a year")
        if (getOccurrences(request).zipWithNext().any { (a, b) -> a.finish.isAfter(b.start) }) throw InvalidRequestException("Dates of a series must not overlap")
    }
}
