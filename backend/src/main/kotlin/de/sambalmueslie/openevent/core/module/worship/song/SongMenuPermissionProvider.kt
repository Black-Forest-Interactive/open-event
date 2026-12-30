package de.sambalmueslie.openevent.core.module.worship.song

import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import jakarta.inject.Singleton

@Singleton
class SongMenuPermissionProvider(
    private val accessService: SongAccessService,
    private val moduleService: ModuleService,
) : MenuPermissionProvider {

    override fun getPermissions(account: Account): Set<String> {
        if (!moduleService.isEnabled(SiteModule.KEY)) return emptySet()
        return accessService.getAccess(account).map { if (it.canManage) SiteRole.SONG_MANAGE.key else SiteRole.SONG_READ.key }.toSet()
    }
}
