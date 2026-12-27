package de.sambalmueslie.openevent.core.module.site

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.db.SiteStorage
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class SiteCrudService(
    private val storage: SiteStorage,
    private val addressService: AddressCrudService,
    private val accountService: AccountCrudService,
    private val permissionSetService: PermissionSetCrudService,
    private val roomService: RoomCrudService,
) : BaseCrudService<Long, Site, SiteChangeRequest, SiteChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(SiteCrudService::class.java)
        private val ROLES = SiteRole.entries.map { it.key }.toSet()
    }

    override fun create(actor: Account, request: SiteChangeRequest, properties: Map<String, Any>): Site {
        isValid(request)
        val address = addressService.create(actor, accountService.getSystemAccount(), request.address)
        val result = storage.create(request, address)
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: SiteChangeRequest): Site {
        val existing = storage.get(id) ?: return create(actor, request, emptyMap())
        isValid(request)
        addressService.update(actor, existing.addressId, request.address)
        val result = storage.update(id, request)
        notifyUpdated(actor, result)
        return result
    }

    override fun delete(actor: Account, id: Long): Site? {
        val site = storage.get(id) ?: return null
        roomService.deleteBySite(actor, site)
        val result = super.delete(actor, id) ?: return null
        addressService.delete(actor, result.addressId)
        return result
    }

    fun getAddress(site: Site): Address? {
        return addressService.get(site.addressId)
    }

    fun getRoles(): Set<String> {
        return ROLES
    }

    fun getRoles(site: Site, account: Account): Set<SiteRole> {
        val accountSetIds = permissionSetService.getByAccount(account).map { it.id }.toSet()
        val keys = storage.getPermissionSets(site).filter { it.id in accountSetIds }.flatMap { it.roles }.toSet()
        return SiteRole.entries.filter { it.key in keys }.toSet()
    }

    fun getActiveSites(account: Account): Map<Site, Set<SiteRole>> {
        if (permissionSetService.getByAccount(account).isEmpty()) return emptyMap()
        return PageableSequence { storage.getAll(it) }.filter { it.status == SiteStatus.ACTIVE }.associateWith { getRoles(it, account) }.filterValues { it.isNotEmpty() }
    }

    fun hasRole(site: Site, account: Account, role: SiteRole): Boolean {
        return role in getRoles(site, account)
    }

    fun getAccounts(site: Site, role: SiteRole): List<Account> {
        return storage.getPermissionSets(site).filter { role.key in it.roles }.flatMap { permissionSetService.getAccounts(it) }.distinctBy { it.id }
    }

    fun getPermissionSets(site: Site): List<PermissionSet> {
        return storage.getPermissionSets(site)
    }

    fun getPermissionSet(site: Site, id: Long): PermissionSet? {
        if (!storage.isAssigned(site, id)) return null
        return permissionSetService.get(id)
    }

    fun createPermissionSet(actor: Account, site: Site, request: PermissionSetChangeRequest): PermissionSet {
        validateRoles(request)
        val result = permissionSetService.create(actor, request)
        storage.assign(site, result)
        return result
    }

    fun updatePermissionSet(actor: Account, site: Site, id: Long, request: PermissionSetChangeRequest): PermissionSet? {
        if (!storage.isAssigned(site, id)) return null
        validateRoles(request)
        return permissionSetService.update(actor, id, request)
    }

    fun deletePermissionSet(actor: Account, site: Site, id: Long): PermissionSet? {
        if (!storage.isAssigned(site, id)) return null
        storage.revoke(site, id)
        return permissionSetService.delete(actor, id)
    }

    private fun validateRoles(request: PermissionSetChangeRequest) {
        val unknown = request.roles - ROLES
        if (unknown.isNotEmpty()) throw InvalidRequestException("Unknown roles $unknown")
    }

    override fun isValid(request: SiteChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.address.street.isBlank()) throw InvalidRequestException("Street cannot be blank")
        if (request.address.zip.isBlank()) throw InvalidRequestException("Zip cannot be blank")
        if (request.address.city.isBlank()) throw InvalidRequestException("City cannot be blank")
    }
}
