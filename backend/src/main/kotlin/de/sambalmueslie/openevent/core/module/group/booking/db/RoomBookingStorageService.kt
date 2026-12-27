package de.sambalmueslie.openevent.core.module.group.booking.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDateTime

@Singleton
class RoomBookingStorageService(
    private val repository: RoomBookingRepository,
    private val converter: RoomBookingConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, RoomBooking, RoomBookingChangeRequest, RoomBookingData>(repository, converter, cacheService, RoomBooking::class, logger), RoomBookingStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(RoomBookingStorageService::class.java)
        private const val ROOM_REFERENCE = "room"
        private const val GROUP_REFERENCE = "group"
        private const val ACCOUNT_REFERENCE = "account"
        private const val STATUS_REFERENCE = "status"
        private const val SERIES_REFERENCE = "series"
    }

    override fun resetCache() {
        invalidateAll()
    }

    override fun create(request: RoomBookingChangeRequest, room: Room, group: Group, account: Account, status: RoomBookingStatus, series: RoomBookingSeries?): RoomBooking {
        val properties = mapOf(ROOM_REFERENCE to room, GROUP_REFERENCE to group, ACCOUNT_REFERENCE to account, STATUS_REFERENCE to status)
        return create(request, if (series == null) properties else properties + (SERIES_REFERENCE to series))
    }

    override fun createData(request: RoomBookingChangeRequest, properties: Map<String, Any>): RoomBookingData {
        val room = properties[ROOM_REFERENCE] as? Room ?: throw InvalidRequestException("Cannot find room")
        val group = properties[GROUP_REFERENCE] as? Group ?: throw InvalidRequestException("Cannot find group")
        val account = properties[ACCOUNT_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        val status = properties[STATUS_REFERENCE] as? RoomBookingStatus ?: throw InvalidRequestException("Cannot find status")
        return RoomBookingData.create(room, group, account, properties[SERIES_REFERENCE] as? RoomBookingSeries, status, request, timeProvider.now())
    }

    override fun updateData(data: RoomBookingData, request: RoomBookingChangeRequest): RoomBookingData {
        return data.update(request, timeProvider.now())
    }

    override fun get(room: Room, from: LocalDateTime, to: LocalDateTime): List<RoomBooking> {
        return repository.findByRoomIdAndStartLessThanAndFinishGreaterThanOrderByStart(room.id, to, from).let { converter.convert(it) }
    }

    override fun getUpcoming(account: Account, from: LocalDateTime): List<RoomBooking> {
        return repository.findByAccountIdAndFinishGreaterThanOrderByStart(account.id, from).let { converter.convert(it) }
    }

    override fun getRequested(rooms: List<Room>, from: LocalDateTime): List<RoomBooking> {
        if (rooms.isEmpty()) return emptyList()
        return repository.findByRoomIdInAndStatusAndFinishGreaterThanOrderByStart(rooms.map { it.id }.toSet(), RoomBookingStatus.REQUESTED, from).let { converter.convert(it) }
    }

    override fun getOverdue(created: LocalDateTime, start: LocalDateTime): List<RoomBooking> {
        val unanswered = repository.findByStatusAndCreatedLessThanEquals(RoomBookingStatus.REQUESTED, created)
        val started = repository.findByStatusAndSeriesIdIsNullAndStartLessThanEquals(RoomBookingStatus.REQUESTED, start)
        return converter.convert((unanswered + started).distinctBy { it.id })
    }

    override fun get(series: RoomBookingSeries): List<RoomBooking> {
        return repository.findBySeriesIdOrderByStart(series.id).let { converter.convert(it) }
    }

    override fun lock(roomId: Long) {
        repository.lockRoom(roomId) ?: throw InvalidRequestException("Cannot find room $roomId")
    }

    override fun isOccupied(roomId: Long, start: LocalDateTime, finish: LocalDateTime): Boolean {
        return repository.existsByRoomIdAndStatusAndStartLessThanAndFinishGreaterThan(roomId, RoomBookingStatus.CONFIRMED, finish, start)
    }

    override fun updateStatus(id: Long, allowed: Set<RoomBookingStatus>, status: RoomBookingStatus, reason: String): RoomBooking {
        val data = repository.findByIdOrNull(id) ?: throw InvalidRequestException("Cannot find booking $id")
        if (data.status !in allowed) throw InvalidRequestException("Booking $id is already ${data.status}")
        return patchData(data) { it.update(status, reason, timeProvider.now()) }
    }
}
