package de.sambalmueslie.openevent.gateway.portal.group

data class GroupSiteInfo(
    val id: Long,
    val name: String,
    val visibleForAll: Boolean,
    val canChange: Boolean,
)
