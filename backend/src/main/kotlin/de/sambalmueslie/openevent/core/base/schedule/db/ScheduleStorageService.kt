package de.sambalmueslie.openevent.core.base.schedule.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ScheduleStorageService(
    repository: ScheduleRepository,
    converter: ScheduleConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Schedule, ScheduleChangeRequest, ScheduleData>(repository, converter, cacheService, Schedule::class, logger), ScheduleStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ScheduleStorageService::class.java)
    }

    override fun createData(request: ScheduleChangeRequest, properties: Map<String, Any>): ScheduleData {
        return ScheduleData.create(request, timeProvider.now())
    }

    override fun updateData(data: ScheduleData, request: ScheduleChangeRequest): ScheduleData {
        return data.update(request, timeProvider.now())
    }
}
