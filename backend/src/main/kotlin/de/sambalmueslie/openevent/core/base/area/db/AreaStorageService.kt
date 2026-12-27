package de.sambalmueslie.openevent.core.base.area.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class AreaStorageService(
    repository: AreaRepository,
    converter: AreaConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Area, AreaChangeRequest, AreaData>(repository, converter, cacheService, Area::class, logger), AreaStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AreaStorageService::class.java)
    }

    override fun createData(request: AreaChangeRequest, properties: Map<String, Any>): AreaData {
        return AreaData.create(request, timeProvider.now())
    }

    override fun updateData(data: AreaData, request: AreaChangeRequest): AreaData {
        return data.update(request, timeProvider.now())
    }
}
