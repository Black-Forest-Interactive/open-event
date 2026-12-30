package de.sambalmueslie.openevent.core.module.worship.music

import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import jakarta.inject.Singleton

@Singleton
class KidsMusicMenuPermissionProvider(
    private val service: KidsMusicService,
    private val memberService: MemberCrudService,
    private val moduleService: ModuleService,
) : MenuPermissionProvider {

    override fun getPermissions(account: Account): Set<String> {
        if (!moduleService.isEnabled(GroupModule.KEY) || !moduleService.isEnabled(SiteModule.KEY)) return emptySet()
        val groupIds = memberService.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
        val hasAccess = service.getSiteIds(groupIds).any { service.getTeam(it) != null && service.getKidsGroups(it).isNotEmpty() }
        return if (hasAccess) setOf(WorshipModule.KIDS_ACCESS) else emptySet()
    }
}
