package de.sambalmueslie.openevent.core.group.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Group(
    override val id: Long,
    val type: GroupType,
    val title: String,
    val shortText: String,
    val longText: String,
    val status: GroupStatus,
    val areaId: Long,
) : BusinessObject<Long>
