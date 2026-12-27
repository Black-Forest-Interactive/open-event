package de.sambalmueslie.openevent.core.module.group.booking.series.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class RoomBookingSeriesStorageService(
    repository: RoomBookingSeriesRepository,
    converter: RoomBookingSeriesConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, RoomBookingSeries, RoomBookingSeriesChangeRequest, RoomBookingSeriesData>(
    repository, converter, cacheService, RoomBookingSeries::class, logger
), RoomBookingSeriesStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(RoomBookingSeriesStorageService::class.java)
        private const val ROOM_REFERENCE = "room"
        private const val GROUP_REFERENCE = "group"
        private const val ACCOUNT_REFERENCE = "account"
        private const val SCHEDULE_REFERENCE = "schedule"
    }

    override fun resetCache() {
        invalidateAll()
    }

    override fun create(request: RoomBookingSeriesChangeRequest, room: Room, group: Group, account: Account, schedule: Schedule): RoomBookingSeries {
        return create(request, mapOf(ROOM_REFERENCE to room, GROUP_REFERENCE to group, ACCOUNT_REFERENCE to account, SCHEDULE_REFERENCE to schedule))
    }

    override fun createData(request: RoomBookingSeriesChangeRequest, properties: Map<String, Any>): RoomBookingSeriesData {
        val room = properties[ROOM_REFERENCE] as? Room ?: throw InvalidRequestException("Cannot find room")
        val group = properties[GROUP_REFERENCE] as? Group ?: throw InvalidRequestException("Cannot find group")
        val account = properties[ACCOUNT_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        val schedule = properties[SCHEDULE_REFERENCE] as? Schedule ?: throw InvalidRequestException("Cannot find schedule")
        return RoomBookingSeriesData.create(room, group, account, schedule, request, timeProvider.now())
    }

    override fun updateData(data: RoomBookingSeriesData, request: RoomBookingSeriesChangeRequest): RoomBookingSeriesData {
        return data.update(request, timeProvider.now())
    }
}
