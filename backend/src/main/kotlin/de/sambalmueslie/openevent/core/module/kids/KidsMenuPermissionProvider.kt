package de.sambalmueslie.openevent.core.module.kids

import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.GroupModule
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.menu.MenuPermissionProvider
import jakarta.inject.Singleton

@Singleton
class KidsMenuPermissionProvider(
    private val service: KidsGroupService,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val accessService: GroupAccessService,
) : MenuPermissionProvider {

    override fun getPermissions(account: Account): Set<String> {
        val groups = groupService.getByIds(service.getAll().map { it.groupId }.toSet()).filter { it.status == GroupStatus.ACTIVE && service.get(it) != null }
        val hasAccess = groups.any { memberService.findByAccount(it, account)?.status == MemberStatus.ACTIVE || accessService.canInvite(account, it) }
        return if (hasAccess) setOf(GroupModule.KIDS_ACCESS) else emptySet()
    }
}
