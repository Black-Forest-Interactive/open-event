package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import jakarta.inject.Singleton

@Singleton
class WorshipMenuPermissionProvider(
    private val accessService: WorshipAccessService,
    private val service: WorshipService,
    private val moduleService: ModuleService,
    private val timeProvider: TimeProvider,
) : MenuPermissionProvider {

    override fun getPermissions(account: Account): Set<String> {
        if (!moduleService.isEnabled(SiteModule.KEY)) return emptySet()
        val permissions = accessService.getAccess(account).map { if (it.canManage) SiteRole.SERVICE_MANAGE.key else SiteRole.SERVICE_READ.key }.toSet()
        return if (permissions.isEmpty() && isInvolved(account)) setOf(SiteRole.SERVICE_READ.key) else permissions
    }

    private fun isInvolved(account: Account): Boolean {
        val today = timeProvider.localNow().toLocalDate()
        return service.getByIds(service.getIds(account)).any { it.status == WorshipStatus.ACTIVE && !it.start.toLocalDate().isBefore(today) }
    }
}
