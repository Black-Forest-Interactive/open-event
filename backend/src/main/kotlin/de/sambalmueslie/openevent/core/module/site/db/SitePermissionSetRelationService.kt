package de.sambalmueslie.openevent.core.module.site.db

import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.db.PermissionSetStorage
import de.sambalmueslie.openevent.core.module.site.api.Site
import jakarta.inject.Singleton

@Singleton
class SitePermissionSetRelationService(
    private val repository: SitePermissionSetRelationRepository,
    private val storage: PermissionSetStorage,
) {

    fun assign(site: Site, permissionSet: PermissionSet) {
        if (isAssigned(site, permissionSet.id)) return
        repository.save(SitePermissionSetRelation(site.id, permissionSet.id))
    }

    fun revoke(site: Site, permissionSetId: Long) {
        repository.deleteBySiteIdAndPermissionSetId(site.id, permissionSetId)
    }

    fun isAssigned(site: Site, permissionSetId: Long): Boolean {
        return repository.existsBySiteIdAndPermissionSetId(site.id, permissionSetId)
    }

    fun get(site: Site): List<PermissionSet> {
        val permissionSetIds = repository.findBySiteId(site.id).map { it.permissionSetId }.toSet()
        return storage.getByIds(permissionSetIds).sortedBy { it.id }
    }

    fun delete(data: SiteData) {
        val permissionSetIds = repository.findBySiteId(data.id).map { it.permissionSetId }
        repository.deleteBySiteId(data.id)
        permissionSetIds.forEach { storage.delete(it) }
    }
}
