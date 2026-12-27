package de.sambalmueslie.openevent.core.base.responsibility.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ResponsibilityStorageService(
    repository: ResponsibilityRepository,
    converter: ResponsibilityConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Responsibility, ResponsibilityChangeRequest, ResponsibilityData>(repository, converter, cacheService, Responsibility::class, logger), ResponsibilityStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ResponsibilityStorageService::class.java)
    }

    override fun createData(request: ResponsibilityChangeRequest, properties: Map<String, Any>): ResponsibilityData {
        return ResponsibilityData.create(request, timeProvider.now())
    }

    override fun updateData(data: ResponsibilityData, request: ResponsibilityChangeRequest): ResponsibilityData {
        return data.update(request, timeProvider.now())
    }
}
