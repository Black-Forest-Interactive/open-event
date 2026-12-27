package de.sambalmueslie.openevent.core.module.site.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class SiteStorageService(
    repository: SiteRepository,
    converter: SiteConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
    private val permissionSetRelationService: SitePermissionSetRelationService,
) : BaseStorageService<Long, Site, SiteChangeRequest, SiteData>(repository, converter, cacheService, Site::class, logger), SiteStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(SiteStorageService::class.java)
        private const val ADDRESS_REFERENCE = "address"
    }

    override fun create(request: SiteChangeRequest, address: Address): Site {
        return create(request, mapOf(ADDRESS_REFERENCE to address))
    }

    override fun createData(request: SiteChangeRequest, properties: Map<String, Any>): SiteData {
        val address = properties[ADDRESS_REFERENCE] as? Address ?: throw InvalidRequestException("Cannot find address")
        return SiteData.create(request, address, timeProvider.now())
    }

    override fun updateData(data: SiteData, request: SiteChangeRequest): SiteData {
        return data.update(request, timeProvider.now())
    }

    override fun assign(site: Site, permissionSet: PermissionSet) {
        permissionSetRelationService.assign(site, permissionSet)
    }

    override fun revoke(site: Site, permissionSetId: Long) {
        permissionSetRelationService.revoke(site, permissionSetId)
    }

    override fun isAssigned(site: Site, permissionSetId: Long): Boolean {
        return permissionSetRelationService.isAssigned(site, permissionSetId)
    }

    override fun getPermissionSets(site: Site): List<PermissionSet> {
        return permissionSetRelationService.get(site)
    }

    override fun deleteDependencies(data: SiteData) {
        permissionSetRelationService.delete(data)
    }
}
