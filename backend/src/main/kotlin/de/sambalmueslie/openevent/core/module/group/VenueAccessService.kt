package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.VenueAccess
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.db.VenueAccessRelation
import de.sambalmueslie.openevent.core.module.group.db.VenueAccessRelationRepository
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class VenueAccessService(
    private val repository: VenueAccessRelationRepository,
    private val groupStorage: GroupStorage,
    private val memberStorage: MemberStorage,
) {

    fun assign(venue: Venue, group: Group) {
        removeDeletedGroups(venue)
        if (repository.existsByVenueIdAndGroupId(venue.id, group.id)) return
        repository.save(VenueAccessRelation(venue.id, group.id))
    }

    fun revoke(venue: Venue, group: Group) {
        repository.deleteByVenueIdAndGroupId(venue.id, group.id)
        removeDeletedGroups(venue)
    }

    fun open(venue: Venue) {
        repository.deleteByVenueId(venue.id)
    }

    fun getAccess(venue: Venue): VenueAccess {
        val groupIds = getGroupIds(venue)
        val groups = groupStorage.getByIds(groupIds).sortedBy { it.id }
        return VenueAccess(groups, groupIds.isNotEmpty() && groups.isEmpty())
    }

    fun isVisible(venue: Venue, account: Account): Boolean {
        val (groups, locked) = getAccess(venue)
        if (locked) return false
        if (groups.isEmpty()) return true
        val ownGroupIds = memberStorage.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
        return groups.any { it.status == GroupStatus.ACTIVE && it.id in ownGroupIds }
    }

    private fun removeDeletedGroups(venue: Venue) {
        val groupIds = getGroupIds(venue)
        val existing = groupStorage.getByIds(groupIds).map { it.id }.toSet()
        (groupIds - existing).forEach { repository.deleteByVenueIdAndGroupId(venue.id, it) }
    }

    private fun getGroupIds(venue: Venue): Set<Long> {
        return repository.findByVenueId(venue.id).map { it.groupId }.toSet()
    }
}
