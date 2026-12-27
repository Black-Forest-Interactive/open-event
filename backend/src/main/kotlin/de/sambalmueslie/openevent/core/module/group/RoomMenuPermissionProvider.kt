package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import jakarta.inject.Singleton

@Singleton
class RoomMenuPermissionProvider(
    private val siteService: SiteCrudService,
    private val moduleService: ModuleService,
) : MenuPermissionProvider {

    companion object {
        val ROLES = setOf(SiteRole.ROOM_BOOK, SiteRole.ROOM_MANAGE)
    }

    override fun getPermissions(account: Account): Set<String> {
        if (!moduleService.isEnabled(SiteModule.KEY)) return emptySet()
        return siteService.getActiveSites(account).values.flatten().filter { it in ROLES }.map { it.key }.toSet()
    }
}
