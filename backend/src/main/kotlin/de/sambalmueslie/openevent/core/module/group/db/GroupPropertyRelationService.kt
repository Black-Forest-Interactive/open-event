package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.property.db.PropertyStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import jakarta.inject.Singleton

@Singleton
class GroupPropertyRelationService(
    private val repository: GroupPropertyRelationRepository,
    private val storage: PropertyStorage,
) {

    fun exists(propertyId: Long): Boolean {
        return repository.existsByPropertyId(propertyId)
    }

    fun get(group: Group): List<GroupProperty> {
        val values = repository.findByGroupId(group.id).associate { it.propertyId to it.value }
        return storage.getByIds(values.keys)
            .sortedBy { it.id }
            .map { GroupProperty(it, values.getValue(it.id)) }
    }

    fun set(group: Group, values: Map<Long, String>) {
        repository.deleteByGroupId(group.id)
        if (values.isEmpty()) return
        repository.saveAll(values.map { GroupPropertyRelation(group.id, it.key, it.value) })
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
