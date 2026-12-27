package de.sambalmueslie.openevent.core.module.site.venue.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest

interface VenueStorage : Storage<Long, Venue, VenueChangeRequest> {
    fun create(request: VenueChangeRequest, room: Room): Venue
    fun findByRoom(room: Room): Venue?
    fun getByRooms(rooms: List<Room>): List<Venue>
}
