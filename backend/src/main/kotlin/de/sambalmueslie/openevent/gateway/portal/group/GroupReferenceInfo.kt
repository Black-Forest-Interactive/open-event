package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.api.GroupReference

data class GroupReferenceInfo(
    val id: Long,
    val title: String,
    val url: String,
    val section: String,
    val description: String,
    val published: Boolean,
) {
    companion object {
        fun create(value: GroupReference) = with(value.reference) { GroupReferenceInfo(id, title, url, section, description, value.published) }
    }
}
