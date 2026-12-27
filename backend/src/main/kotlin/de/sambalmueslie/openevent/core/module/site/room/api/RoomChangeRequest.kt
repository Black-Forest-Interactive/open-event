package de.sambalmueslie.openevent.core.module.site.room.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class RoomChangeRequest(
    val name: String,
    val label: String,
    val floor: Int?,
    val capacity: Int?,
    val type: RoomType,
    val status: RoomStatus,
    val confirmationRequired: Boolean,
) : BusinessObjectChangeRequest
