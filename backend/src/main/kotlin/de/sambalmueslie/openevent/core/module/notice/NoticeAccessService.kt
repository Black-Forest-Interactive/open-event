package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class NoticeAccessService(
    private val siteService: SiteCrudService,
) {

    fun getSites(): List<Site> {
        return PageableSequence { siteService.getAll(it) }.filter { it.status == SiteStatus.ACTIVE }.sortedBy { it.name }.toList()
    }

    fun getNames(siteIds: Set<Long>): Map<Long, String> {
        return siteService.getByIds(siteIds).associate { it.id to it.name }
    }

    fun getManagedSiteIds(account: Account): Set<Long> {
        return siteService.getActiveSites(account).filterValues { SiteRole.NOTICE_MANAGE in it }.keys.map { it.id }.toSet()
    }

    fun getManagers(siteId: Long): List<Account> {
        val site = getActiveSite(siteId) ?: return emptyList()
        return siteService.getAccounts(site, SiteRole.NOTICE_MANAGE)
    }

    fun getActiveSite(siteId: Long): Site? {
        return siteService.get(siteId)?.takeIf { it.status == SiteStatus.ACTIVE }
    }
}
