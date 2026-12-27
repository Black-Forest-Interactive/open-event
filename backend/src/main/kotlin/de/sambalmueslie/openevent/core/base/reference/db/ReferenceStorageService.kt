package de.sambalmueslie.openevent.core.base.reference.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class ReferenceStorageService(
    repository: ReferenceRepository,
    converter: ReferenceConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Reference, ReferenceChangeRequest, ReferenceData>(repository, converter, cacheService, Reference::class, logger), ReferenceStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ReferenceStorageService::class.java)
    }

    override fun createData(request: ReferenceChangeRequest, properties: Map<String, Any>): ReferenceData {
        return ReferenceData.create(request, timeProvider.now())
    }

    override fun updateData(data: ReferenceData, request: ReferenceChangeRequest): ReferenceData {
        return data.update(request, timeProvider.now())
    }
}
