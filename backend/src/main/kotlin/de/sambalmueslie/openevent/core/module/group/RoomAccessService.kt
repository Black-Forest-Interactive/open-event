package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.RoomAccess
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.db.RoomAccessRelation
import de.sambalmueslie.openevent.core.module.group.db.RoomAccessRelationRepository
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class RoomAccessService(
    private val repository: RoomAccessRelationRepository,
    private val groupStorage: GroupStorage,
    private val memberStorage: MemberStorage,
    private val siteService: SiteCrudService,
    private val roomService: RoomCrudService,
) {

    fun assign(room: Room, group: Group) {
        if (repository.existsByRoomIdAndGroupId(room.id, group.id)) return
        repository.save(RoomAccessRelation(room.id, group.id))
    }

    fun revoke(room: Room, group: Group) {
        repository.deleteByRoomIdAndGroupId(room.id, group.id)
    }

    fun getGroups(room: Room): List<Group> {
        val groupIds = repository.findByRoomId(room.id).map { it.groupId }.toSet()
        return groupStorage.getByIds(groupIds).sortedBy { it.id }
    }

    fun getAccess(account: Account): List<RoomAccess> {
        val sites = siteService.getActiveSites(account)
        if (sites.isEmpty()) return emptyList()
        val ownGroupIds = getOwnGroupIds(account)
        return sites.entries.sortedBy { it.key.name.lowercase() }.flatMap { (site, roles) -> roomService.get(site).mapNotNull { getAccess(it, site, roles, ownGroupIds) } }
    }

    fun getAccess(room: Room, account: Account): RoomAccess? {
        val site = siteService.get(room.siteId)?.takeIf { it.status == SiteStatus.ACTIVE } ?: return null
        return getAccess(room, site, siteService.getRoles(site, account), getOwnGroupIds(account))
    }

    fun getManagers(room: Room): List<Account> {
        val site = siteService.get(room.siteId) ?: return emptyList()
        return siteService.getAccounts(site, SiteRole.ROOM_MANAGE)
    }

    fun getBookableGroups(room: Room, account: Account): List<Group> {
        return getAccess(room, account)?.groups.orEmpty()
    }

    private fun getAccess(room: Room, site: Site, roles: Set<SiteRole>, ownGroupIds: Set<Long>): RoomAccess? {
        if (room.status != RoomStatus.ACTIVE) return null
        val groups = if (SiteRole.ROOM_BOOK in roles) getGroups(room).filter { it.status == GroupStatus.ACTIVE && it.id in ownGroupIds } else emptyList()
        val canManage = SiteRole.ROOM_MANAGE in roles
        if (groups.isEmpty() && !canManage) return null
        return RoomAccess(room, site, groups, canManage)
    }

    private fun getOwnGroupIds(account: Account): Set<Long> {
        return memberStorage.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
    }
}
