package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.db.ReferenceStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import jakarta.inject.Singleton

@Singleton
class GroupReferenceRelationService(
    private val repository: GroupReferenceRelationRepository,
    private val storage: ReferenceStorage,
) {

    fun assign(group: Group, reference: Reference) {
        if (repository.existsByGroupIdAndReferenceId(group.id, reference.id)) return
        repository.save(GroupReferenceRelation(group.id, reference.id))
    }

    fun revoke(group: Group, reference: Reference) {
        repository.deleteByGroupIdAndReferenceId(group.id, reference.id)
    }

    fun get(group: Group): List<Reference> {
        val referenceIds = repository.findByGroupId(group.id).map { it.referenceId }.toSet()
        return storage.getByIds(referenceIds).sortedBy { it.id }
    }

    fun delete(data: GroupData) {
        val referenceIds = repository.findByGroupId(data.id).map { it.referenceId }
        repository.deleteByGroupId(data.id)
        referenceIds.forEach { storage.delete(it) }
    }
}
