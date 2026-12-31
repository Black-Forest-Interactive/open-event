package de.sambalmueslie.openevent.gateway.backoffice.group

import de.sambalmueslie.openevent.core.module.group.api.Group

data class GroupDetailInfo(
    val group: Group,
    val categoryIds: Set<Long>,
    val audienceIds: Set<Long>,
    val properties: Map<Long, String>,
    val site: String?,
    val canManageMembers: Boolean,
)
