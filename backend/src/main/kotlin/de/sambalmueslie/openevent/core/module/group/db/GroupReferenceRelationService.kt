package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.db.ReferenceStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupReference
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class GroupReferenceRelationService(
    private val repository: GroupReferenceRelationRepository,
    private val storage: ReferenceStorage,
) {

    fun assign(group: Group, reference: Reference) {
        if (repository.existsByGroupIdAndReferenceId(group.id, reference.id)) return
        val position = repository.findByGroupIdOrderByPosition(group.id).lastOrNull()?.let { it.position + 1 } ?: 0
        repository.save(GroupReferenceRelation(group.id, reference.id, position))
    }

    fun revoke(group: Group, reference: Reference) {
        repository.deleteByGroupIdAndReferenceId(group.id, reference.id)
    }

    fun get(group: Group): List<GroupReference> {
        val relations = repository.findByGroupIdOrderByPosition(group.id)
        val references = storage.getByIds(relations.map { it.referenceId }.toSet()).associateBy { it.id }
        return relations.mapNotNull { relation -> references[relation.referenceId]?.let { GroupReference(it, relation.published) } }
    }

    fun setPublished(group: Group, reference: Reference, published: Boolean) {
        repository.updatePublished(group.id, reference.id, published)
    }

    @Transactional
    open fun sort(group: Group, referenceIds: List<Long>) {
        referenceIds.forEachIndexed { index, referenceId -> repository.updatePosition(group.id, referenceId, index) }
    }

    fun delete(data: GroupData) {
        val referenceIds = repository.findByGroupIdOrderByPosition(data.id).map { it.referenceId }
        repository.deleteByGroupId(data.id)
        referenceIds.forEach { storage.delete(it) }
    }
}
