package de.sambalmueslie.openevent.core.module.group.api

data class GroupSiteChangeRequest(
    val siteId: Long,
    val visibleForAll: Boolean = false,
)
