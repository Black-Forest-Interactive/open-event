package de.sambalmueslie.openevent.core.module.site.venue

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.db.VenueStorage
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class VenueCrudService(
    private val storage: VenueStorage,
    private val layoutService: VenueLayoutCrudService,
) : BaseCrudService<Long, Venue, VenueChangeRequest, VenueChangeListener>(storage) {

    companion object {
        private const val MAX_LENGTH = 255
    }

    fun findByRoom(room: Room): Venue? {
        return storage.findByRoom(room)
    }

    fun getByRooms(rooms: List<Room>): List<Venue> {
        return storage.getByRooms(rooms)
    }

    fun create(actor: Account, room: Room, request: VenueChangeRequest): Venue {
        isValid(request)
        if (storage.findByRoom(room) != null) throw InvalidRequestException("Room ${room.id} already has a venue")
        val result = storage.create(request, room)
        notifyCreated(actor, result)
        return result
    }

    override fun delete(actor: Account, id: Long): Venue? {
        val venue = storage.get(id) ?: return null
        layoutService.deleteByVenue(actor, venue)
        return super.delete(actor, id)
    }

    fun deleteByRoom(actor: Account, room: Room): Venue? {
        val venue = storage.findByRoom(room) ?: return null
        return delete(actor, venue.id)
    }

    override fun isValid(request: VenueChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.name.length > MAX_LENGTH) throw InvalidRequestException("Name is too long")
    }
}
