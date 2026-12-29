package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import jakarta.inject.Singleton

@Singleton
class GroupMenuPermissionProvider(private val accessService: GroupAccessService) : MenuPermissionProvider {

    companion object {
        const val SITE_ACCESS = "group.site"
    }

    override fun getPermissions(account: Account): Set<String> {
        return if (accessService.hasSiteAccess(account)) setOf(SITE_ACCESS) else emptySet()
    }
}
