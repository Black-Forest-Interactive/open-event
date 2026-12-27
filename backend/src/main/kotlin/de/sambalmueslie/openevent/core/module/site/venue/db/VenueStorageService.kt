package de.sambalmueslie.openevent.core.module.site.venue.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class VenueStorageService(
    private val repository: VenueRepository,
    private val converter: VenueConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Venue, VenueChangeRequest, VenueData>(repository, converter, cacheService, Venue::class, logger), VenueStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(VenueStorageService::class.java)
        private const val ROOM_REFERENCE = "room"
    }

    override fun create(request: VenueChangeRequest, room: Room): Venue {
        return create(request, mapOf(ROOM_REFERENCE to room))
    }

    override fun createData(request: VenueChangeRequest, properties: Map<String, Any>): VenueData {
        val room = properties[ROOM_REFERENCE] as? Room ?: throw InvalidRequestException("Cannot find room")
        return VenueData.create(room, request, timeProvider.now())
    }

    override fun updateData(data: VenueData, request: VenueChangeRequest): VenueData {
        return data.update(request, timeProvider.now())
    }

    override fun findByRoom(room: Room): Venue? {
        return repository.findByRoomId(room.id)?.convert()
    }

    override fun getByRooms(rooms: List<Room>): List<Venue> {
        if (rooms.isEmpty()) return emptyList()
        return repository.findByRoomIdIn(rooms.map { it.id }.toSet()).let { converter.convert(it) }
    }
}
