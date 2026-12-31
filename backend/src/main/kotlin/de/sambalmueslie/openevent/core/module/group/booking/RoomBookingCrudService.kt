package de.sambalmueslie.openevent.core.module.group.booking

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.db.RoomBookingStorage
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.time.LocalDateTime

@Singleton
class RoomBookingCrudService(
    private val storage: RoomBookingStorage,
    private val ruleService: RoomBookingRuleService,
    private val timeProvider: TimeProvider,
) : BaseCrudService<Long, RoomBooking, RoomBookingChangeRequest, RoomBookingChangeListener>(storage) {

    companion object {
        private const val MAX_LENGTH = 255
        private val OPEN = setOf(RoomBookingStatus.REQUESTED)
        private val CANCELABLE = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
    }

    fun get(room: Room, from: LocalDateTime, to: LocalDateTime): List<RoomBooking> {
        return storage.get(room, from, to)
    }

    fun getUpcoming(account: Account): List<RoomBooking> {
        return storage.getUpcoming(account, timeProvider.now())
    }

    fun getRequested(rooms: List<Room>): List<RoomBooking> {
        return storage.getRequested(rooms, timeProvider.now())
    }

    fun isAvailable(booking: RoomBooking): Boolean {
        return !storage.isOccupied(booking.roomId, booking.start, booking.finish)
    }

    fun create(actor: Account, room: Room, group: Group, request: RoomBookingChangeRequest, previous: RoomBooking? = null, pastAllowed: Boolean = false): RoomBooking {
        if (pastAllowed) checkRequest(request) else isValid(request)
        ruleService.checkBookable(actor, room, group)
        val status = getStatus(room, request, previous)
        val (canceled, result) = withLocks(setOfNotNull(room.id, previous?.roomId)) {
            val canceled = previous?.let { storage.get(it.id) }?.takeIf { it.status in CANCELABLE }?.let { storage.updateStatus(it.id, CANCELABLE, RoomBookingStatus.CANCELED, "") }
            checkAvailable(room.id, request.start, request.finish)
            Pair(canceled, storage.create(request, room, group, actor, status))
        }
        canceled?.let { booking ->
            notifyUpdated(actor, booking)
            notify { it.handleCanceled(actor, booking) }
        }
        notifyCreated(actor, result)
        return result
    }

    private fun getStatus(room: Room, request: RoomBookingChangeRequest, previous: RoomBooking?): RoomBookingStatus {
        val now = timeProvider.now()
        if (!room.confirmationRequired || !request.finish.isAfter(now)) return RoomBookingStatus.CONFIRMED
        if (!request.start.isBefore(now)) return RoomBookingStatus.REQUESTED
        val approved = previous?.status == RoomBookingStatus.CONFIRMED && previous.roomId == room.id && request.start >= previous.start && request.finish <= previous.finish
        if (!approved) throw InvalidRequestException("Room ${room.id} needs to be confirmed before the start")
        return RoomBookingStatus.CONFIRMED
    }

    override fun update(actor: Account, id: Long, request: RoomBookingChangeRequest): RoomBooking {
        throw InvalidRequestException("Bookings cannot be changed")
    }

    fun confirm(actor: Account, booking: RoomBooking): RoomBooking {
        ruleService.checkManager(actor, booking.roomId)
        checkSingle(booking)
        val result = changeStatus(actor, booking, OPEN, RoomBookingStatus.CONFIRMED) { checkAvailable(booking.roomId, booking.start, booking.finish) }
        notify { it.handleConfirmed(actor, result) }
        return result
    }

    fun reject(actor: Account, booking: RoomBooking, reason: String): RoomBooking {
        ruleService.checkManager(actor, booking.roomId)
        ruleService.checkReason(reason)
        checkSingle(booking)
        val result = changeStatus(actor, booking, OPEN, RoomBookingStatus.REJECTED, reason)
        notify { it.handleRejected(actor, result) }
        return result
    }

    fun getOverdue(): List<RoomBooking> {
        val now = timeProvider.now()
        return storage.getOverdue(now.minusDays(RoomBookingRuleService.EXPIRATION_DAYS), now)
    }

    fun expire(actor: Account, booking: RoomBooking): RoomBooking {
        checkSingle(booking)
        val result = changeStatus(actor, booking, OPEN, RoomBookingStatus.EXPIRED)
        notify { it.handleExpired(actor, result) }
        return result
    }

    fun cancel(actor: Account, booking: RoomBooking): RoomBooking {
        if (booking.accountId != actor.id) ruleService.checkManager(actor, booking.roomId)
        val result = changeStatus(actor, booking, CANCELABLE, RoomBookingStatus.CANCELED)
        notify { it.handleCanceled(actor, result) }
        return result
    }

    private fun <T : Any> withLocks(roomIds: Set<Long>, action: () -> T): T =
        roomIds.sorted().foldRight(action) { roomId, next -> { ruleService.withLock(roomId, next) } }()

    private fun changeStatus(actor: Account, booking: RoomBooking, allowed: Set<RoomBookingStatus>, status: RoomBookingStatus, reason: String = "", check: () -> Unit = {}): RoomBooking {
        val result = ruleService.withLock(booking.roomId) {
            check()
            storage.updateStatus(booking.id, allowed, status, reason)
        }
        notifyUpdated(actor, result)
        return result
    }

    private fun checkSingle(booking: RoomBooking) {
        if (booking.seriesId != null) throw InvalidRequestException("Booking ${booking.id} can only be decided with its series")
    }

    private fun checkAvailable(roomId: Long, start: LocalDateTime, finish: LocalDateTime) {
        if (storage.isOccupied(roomId, start, finish)) throw InvalidRequestException("Room $roomId is already booked")
    }

    override fun isValid(request: RoomBookingChangeRequest) {
        checkRequest(request)
        if (request.start.isBefore(timeProvider.now())) throw InvalidRequestException("Start must not be in the past")
    }

    private fun checkRequest(request: RoomBookingChangeRequest) {
        if (request.title.isBlank()) throw InvalidRequestException("Title cannot be blank")
        if (request.title.length > MAX_LENGTH) throw InvalidRequestException("Title is too long")
        if (!request.finish.isAfter(request.start)) throw InvalidRequestException("Finish must be after start")
    }
}
