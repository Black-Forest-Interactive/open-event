package de.sambalmueslie.openevent.core.module.site.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest

interface SiteStorage : Storage<Long, Site, SiteChangeRequest> {
    fun create(request: SiteChangeRequest, address: Address): Site
    fun assign(site: Site, permissionSet: PermissionSet)
    fun revoke(site: Site, permissionSetId: Long)
    fun isAssigned(site: Site, permissionSetId: Long): Boolean
    fun getPermissionSets(site: Site): List<PermissionSet>
}
