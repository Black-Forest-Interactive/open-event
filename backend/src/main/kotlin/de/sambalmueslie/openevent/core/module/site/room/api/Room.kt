package de.sambalmueslie.openevent.core.module.site.room.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Room(
    override val id: Long,
    val siteId: Long,
    val name: String,
    val label: String,
    val floor: Int?,
    val capacity: Int?,
    val type: RoomType,
    val status: RoomStatus,
    val confirmationRequired: Boolean,
) : BusinessObject<Long>
