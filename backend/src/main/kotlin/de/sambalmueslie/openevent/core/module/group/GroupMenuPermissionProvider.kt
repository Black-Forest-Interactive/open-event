package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.module.group.appointment.GroupLineupService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import jakarta.inject.Singleton

@Singleton
class GroupMenuPermissionProvider(
    private val accessService: GroupAccessService,
    private val lineupService: GroupLineupService,
) : MenuPermissionProvider {

    companion object {
        const val SITE_ACCESS = "group.site"
        const val LINEUP_ACCESS = "group.lineup"
    }

    override fun getPermissions(account: Account): Set<String> {
        return setOfNotNull(
            SITE_ACCESS.takeIf { accessService.hasSiteAccess(account) },
            LINEUP_ACCESS.takeIf { lineupService.getTeams(account, true).isNotEmpty() },
        )
    }
}
