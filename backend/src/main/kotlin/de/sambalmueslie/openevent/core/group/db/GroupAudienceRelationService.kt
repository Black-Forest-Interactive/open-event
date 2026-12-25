package de.sambalmueslie.openevent.core.group.db

import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.audience.db.AudienceStorage
import de.sambalmueslie.openevent.core.group.api.Group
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
