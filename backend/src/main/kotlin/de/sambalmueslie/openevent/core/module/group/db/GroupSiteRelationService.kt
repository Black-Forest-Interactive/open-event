package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupSite
import de.sambalmueslie.openevent.core.module.site.api.Site
import jakarta.inject.Singleton

@Singleton
class GroupSiteRelationService(
    private val repository: GroupSiteRelationRepository,
) {

    fun assign(group: Group, site: Site, visibleForAll: Boolean) {
        val relation = GroupSiteRelation(group.id, site.id, visibleForAll)
        if (repository.findByGroupId(group.id) == null) repository.save(relation) else repository.update(relation)
    }

    fun revoke(group: Group) {
        repository.deleteByGroupId(group.id)
    }

    fun get(group: Group): GroupSite? {
        return repository.findByGroupId(group.id)?.convert()
    }

    fun get(site: Site): Map<Long, GroupSite> {
        return repository.findBySiteId(site.id).associate { it.groupId to it.convert() }
    }

    fun getAll(): Map<Long, GroupSite> {
        return repository.findAll().associate { it.groupId to it.convert() }
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
