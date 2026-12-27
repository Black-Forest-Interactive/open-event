package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.db.PermissionSetStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import jakarta.inject.Singleton

@Singleton
class GroupPermissionSetRelationService(
    private val repository: GroupPermissionSetRelationRepository,
    private val storage: PermissionSetStorage,
) {

    fun assign(group: Group, permissionSet: PermissionSet) {
        if (repository.existsByGroupIdAndPermissionSetId(group.id, permissionSet.id)) return
        repository.save(GroupPermissionSetRelation(group.id, permissionSet.id))
    }

    fun revoke(group: Group, permissionSet: PermissionSet) {
        repository.deleteByGroupIdAndPermissionSetId(group.id, permissionSet.id)
    }

    fun get(groups: List<Group>): List<PermissionSet> {
        if (groups.isEmpty()) return emptyList()
        val permissionSetIds = repository.findByGroupIdIn(groups.map { it.id }).map { it.permissionSetId }.toSet()
        return storage.getByIds(permissionSetIds).sortedBy { it.id }
    }

    fun getGroupIds(permissionSet: PermissionSet): Set<Long> {
        return repository.findByPermissionSetId(permissionSet.id).map { it.groupId }.toSet()
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
