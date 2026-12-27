package de.sambalmueslie.openevent.core.module.site.room.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class RoomStorageService(
    private val repository: RoomRepository,
    private val converter: RoomConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Room, RoomChangeRequest, RoomData>(repository, converter, cacheService, Room::class, logger), RoomStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(RoomStorageService::class.java)
        private const val SITE_REFERENCE = "site"
    }

    override fun create(request: RoomChangeRequest, site: Site): Room {
        return create(request, mapOf(SITE_REFERENCE to site))
    }

    override fun createData(request: RoomChangeRequest, properties: Map<String, Any>): RoomData {
        val site = properties[SITE_REFERENCE] as? Site ?: throw InvalidRequestException("Cannot find site")
        return RoomData.create(site, request, timeProvider.now())
    }

    override fun updateData(data: RoomData, request: RoomChangeRequest): RoomData {
        return data.update(request, timeProvider.now())
    }

    override fun get(site: Site): List<Room> {
        return repository.findBySiteId(site.id).let { converter.convert(it) }
    }
}
