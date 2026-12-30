package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupVisibility
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton

@Singleton
class GroupAccessService(
    private val groupStorage: GroupStorage,
    private val memberStorage: MemberStorage,
    private val siteService: SiteCrudService,
    private val moduleService: ModuleService,
) {

    companion object {
        private val MANAGE_ROLES = setOf(SiteRole.GROUP_READ, SiteRole.GROUP_MANAGE)
    }

    fun getVisibility(account: Account, readAll: Boolean): GroupVisibility {
        if (!moduleService.isEnabled(SiteModule.KEY)) return GroupVisibility(readAll, emptySet(), emptySet(), emptySet())
        val roles = siteService.getActiveSites(account).mapKeys { it.key.id }
        return GroupVisibility(
            readAll,
            PageableSequence { siteService.getAll(it) }.filter { it.status == SiteStatus.ACTIVE }.map { it.id }.toSet(),
            roles.filterValues { SiteRole.GROUP_READ in it }.keys,
            roles.filterValues { it.containsAll(MANAGE_ROLES) }.keys,
        )
    }

    fun hasSiteAccess(account: Account): Boolean {
        if (getVisibility(account, false).readableSiteIds.isNotEmpty()) return true
        return memberStorage.getByAccount(account).any { it.status != MemberStatus.INACTIVE && groupStorage.getSites().containsKey(it.groupId) }
    }

    fun getInvolved(account: Account, readAll: Boolean): List<Group> {
        val managedSiteIds = getVisibility(account, readAll).managedSiteIds
        val memberIds = memberStorage.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
        val managedIds = groupStorage.getSites().filterValues { it.siteId in managedSiteIds }.keys
        return groupStorage.getByIds(memberIds + managedIds)
            .filter { it.status == GroupStatus.ACTIVE && (it.id in memberIds || canInvite(account, it)) && isReachable(account, it, readAll) }
    }

    fun getByStatus(account: Account, readAll: Boolean, status: GroupStatus, pageable: Pageable): Page<Group> {
        val visibility = getVisibility(account, readAll)
        val members = memberStorage.getByAccount(account).associateBy { it.groupId }
        val (reachable, hidden) = groupStorage.getSites().entries.partition { visibility.isReachable(it.value, members[it.key]) }
        if (readAll) return groupStorage.getByStatusNotIn(status, hidden.map { it.key }.toSet(), pageable)
        return groupStorage.getByStatusIn(status, reachable.map { it.key }.toSet(), pageable)
    }

    fun isReachable(account: Account, group: Group, readAll: Boolean): Boolean {
        return getVisibility(account, readAll).isReachable(groupStorage.getSite(group), memberStorage.findByAccount(group, account))
    }

    fun isReadable(account: Account, group: Group, readAll: Boolean): Boolean {
        if (!isReachable(account, group, readAll)) return false
        return group.status != GroupStatus.DRAFT || isModerator(memberStorage.findByAccount(group, account)) || isManager(account, group)
    }

    fun isManager(account: Account, group: Group): Boolean {
        val site = groupStorage.getSite(group) ?: return false
        return isManager(account, site.siteId)
    }

    fun isManager(account: Account, siteId: Long): Boolean {
        return siteId in getVisibility(account, false).managedSiteIds
    }

    fun canManageMembers(account: Account, group: Group): Boolean {
        return isManager(account, group) && !hasPermissionSets(group)
    }

    fun canInvite(account: Account, group: Group): Boolean {
        return isModerator(memberStorage.findByAccount(group, account)) || canManageMembers(account, group)
    }

    fun canAddMembers(account: Account, group: Group): Boolean {
        return moduleService.isEnabled(SiteModule.KEY) && group.status == GroupStatus.ACTIVE && groupStorage.getSite(group) != null && canInvite(account, group)
    }

    fun canMail(account: Account, group: Group): Boolean {
        val member = memberStorage.findByAccount(group, account)
        return member?.status == MemberStatus.ACTIVE && member.role == MemberRole.LEADER || canManageMembers(account, group)
    }

    fun hasPermissionSets(group: Group): Boolean {
        return groupStorage.getPermissionSets(listOf(group)).isNotEmpty()
    }

    private fun isModerator(member: Member?): Boolean {
        return member != null && member.status == MemberStatus.ACTIVE && member.role != MemberRole.MEMBER
    }
}
