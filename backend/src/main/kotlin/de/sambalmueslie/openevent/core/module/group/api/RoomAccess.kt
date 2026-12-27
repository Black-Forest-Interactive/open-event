package de.sambalmueslie.openevent.core.module.group.api

import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room

data class RoomAccess(
    val room: Room,
    val site: Site,
    val groups: List<Group>,
    val canManage: Boolean,
)
