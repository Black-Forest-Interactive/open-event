package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.audience.db.AudienceStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import jakarta.inject.Singleton

@Singleton
class GroupAudienceRelationService(
    private val repository: GroupAudienceRelationRepository,
    private val storage: AudienceStorage,
) {

    fun get(group: Group): List<Audience> {
        val audienceIds = repository.findByGroupId(group.id).map { it.audienceId }.toSet()
        return storage.getByIds(audienceIds)
    }

    fun set(group: Group, audiences: List<Audience>) {
        val existingIds = repository.findByGroupId(group.id).map { it.audienceId }.toSet()
        val newIds = audiences.map { it.id }.toSet()

        val toAdd = (newIds - existingIds).map { GroupAudienceRelation(group.id, it) }
        if (toAdd.isNotEmpty()) repository.saveAll(toAdd)

        (existingIds - newIds).forEach { repository.deleteByAudienceIdAndGroupId(it, group.id) }
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
