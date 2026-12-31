package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import jakarta.inject.Singleton

@Singleton
class NoticeMenuPermissionProvider(private val moduleService: ModuleService) : MenuPermissionProvider {

    override fun getPermissions(account: Account): Set<String> {
        return if (moduleService.isEnabled(SiteModule.KEY)) setOf(NoticeModule.ACCESS) else emptySet()
    }

}
