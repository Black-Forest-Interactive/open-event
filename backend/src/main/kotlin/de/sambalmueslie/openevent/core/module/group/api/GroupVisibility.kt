package de.sambalmueslie.openevent.core.module.group.api

import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus

data class GroupVisibility(
    val readAll: Boolean,
    val activeSiteIds: Set<Long>,
    val readableSiteIds: Set<Long>,
    val managedSiteIds: Set<Long>,
) {
    fun isReachable(site: GroupSite?, member: Member?): Boolean = when {
        site == null -> readAll
        member != null && member.status != MemberStatus.INACTIVE -> true
        site.siteId in readableSiteIds -> true
        else -> readAll && site.visibleForAll && site.siteId in activeSiteIds
    }
}
