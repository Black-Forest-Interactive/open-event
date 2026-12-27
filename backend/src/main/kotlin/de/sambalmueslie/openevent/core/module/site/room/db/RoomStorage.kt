package de.sambalmueslie.openevent.core.module.site.room.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest

interface RoomStorage : Storage<Long, Room, RoomChangeRequest> {
    fun create(request: RoomChangeRequest, site: Site): Room
    fun get(site: Site): List<Room>
}
