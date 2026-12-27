package de.sambalmueslie.openevent.core.module.venue.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.module.venue.api.Venue
import de.sambalmueslie.openevent.core.module.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class VenueStorageService(
    repository: VenueRepository,
    converter: VenueConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Venue, VenueChangeRequest, VenueData>(repository, converter, cacheService, Venue::class, logger), VenueStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(VenueStorageService::class.java)
    }

    override fun createData(request: VenueChangeRequest, properties: Map<String, Any>): VenueData {
        return VenueData.create(request, timeProvider.now())
    }

    override fun updateData(data: VenueData, request: VenueChangeRequest): VenueData {
        return data.update(request, timeProvider.now())
    }
}
