package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupType

data class GroupEventHost(
    val id: Long,
    val title: String,
    val type: GroupType,
    val readable: Boolean,
) {
    companion object {
        fun create(group: Group, readable: Boolean) = GroupEventHost(group.id, group.title, group.type, readable)
    }
}
