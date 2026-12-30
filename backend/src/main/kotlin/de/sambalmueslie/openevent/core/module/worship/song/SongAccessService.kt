package de.sambalmueslie.openevent.core.module.worship.song

import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.worship.song.api.SongAccess
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class SongAccessService(
    private val siteService: SiteCrudService,
) {

    fun getAccess(account: Account): List<SongAccess> {
        return siteService.getActiveSites(account).mapNotNull { (site, roles) -> getAccess(site, roles) }.sortedBy { it.site.name.lowercase() }
    }

    fun getAccess(account: Account, siteId: Long): SongAccess? {
        val site = siteService.get(siteId)?.takeIf { it.status == SiteStatus.ACTIVE } ?: return null
        return getAccess(site, siteService.getRoles(site, account))
    }

    private fun getAccess(site: Site, roles: Set<SiteRole>): SongAccess? {
        val canManage = SiteRole.SONG_MANAGE in roles
        return if (canManage || SiteRole.SONG_READ in roles) SongAccess(site, canManage) else null
    }
}
