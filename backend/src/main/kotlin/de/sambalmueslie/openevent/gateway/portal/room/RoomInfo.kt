package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.core.module.group.api.RoomAccess
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType

data class RoomInfo(
    val id: Long,
    val siteId: Long,
    val siteName: String,
    val name: String,
    val label: String,
    val floor: Int?,
    val capacity: Int?,
    val type: RoomType,
    val confirmationRequired: Boolean,
    val groups: List<RoomGroupInfo>,
    val canManage: Boolean,
) {
    companion object {
        fun create(access: RoomAccess): RoomInfo {
            val room = access.room
            return RoomInfo(
                room.id, access.site.id, access.site.name, room.name, room.label, room.floor, room.capacity, room.type, room.confirmationRequired,
                access.groups.map { RoomGroupInfo(it.id, it.title) }, access.canManage
            )
        }
    }
}
