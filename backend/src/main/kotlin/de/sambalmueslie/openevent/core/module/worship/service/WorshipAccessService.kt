package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipAccess
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class WorshipAccessService(
    private val siteService: SiteCrudService,
) {

    fun getAccess(account: Account): List<WorshipAccess> {
        return siteService.getActiveSites(account).mapNotNull { (site, roles) -> getAccess(site, roles) }.sortedBy { it.site.name.lowercase() }
    }

    fun getAccess(account: Account, siteId: Long): WorshipAccess? {
        val site = siteService.get(siteId)?.takeIf { it.status == SiteStatus.ACTIVE } ?: return null
        return getAccess(site, siteService.getRoles(site, account))
    }

    private fun getAccess(site: Site, roles: Set<SiteRole>): WorshipAccess? {
        val canManage = SiteRole.SERVICE_MANAGE in roles
        return if (canManage || SiteRole.SERVICE_READ in roles) WorshipAccess(site, canManage) else null
    }
}
