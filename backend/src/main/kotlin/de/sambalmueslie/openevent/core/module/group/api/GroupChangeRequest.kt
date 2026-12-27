package de.sambalmueslie.openevent.core.module.group.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class GroupChangeRequest(
    val type: GroupType,
    val title: String,
    val shortText: String,
    val longText: String,
    val status: GroupStatus,
    val areaId: Long,
    val categoryIds: Set<Long>,
    val audienceIds: Set<Long>,
    val properties: Map<Long, String>,
    val openForRequests: Boolean = true,
    val maxMembers: Int? = null,
) : BusinessObjectChangeRequest
