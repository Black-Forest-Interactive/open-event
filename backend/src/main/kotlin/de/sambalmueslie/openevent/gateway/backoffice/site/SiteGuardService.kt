package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class SiteGuardService(
    private val service: SiteCrudService,
    private val permissionSetService: PermissionSetCrudService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "site.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Site API")

    fun get(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id) }

    fun getAll(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_ADMIN) { service.getAll(pageable) }

    fun getAddress(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { service.getAddress(it) } }

    fun getRoles(auth: Authentication) = auth.checkPermission(PERMISSION_ADMIN) { service.getRoles() }

    fun create(auth: Authentication, request: SiteChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.create(accountService.find(auth), request) }
        }

    fun update(auth: Authentication, id: Long, request: SiteChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.update(accountService.find(auth), id, request) }
        }

    fun delete(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceDelete(auth) { service.delete(accountService.find(auth), id) }
        }

    fun getPermissionSets(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id)?.let { service.getPermissionSets(it) } }

    fun createPermissionSet(auth: Authentication, id: Long, request: PermissionSetChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceCreate(auth, request) { service.createPermissionSet(accountService.find(auth), site, request) }
        }

    fun updatePermissionSet(auth: Authentication, id: Long, permissionSetId: Long, request: PermissionSetChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.UPDATE, permissionSetId.toString(), request) {
                service.updatePermissionSet(accountService.find(auth), site, permissionSetId, request)
            }
        }

    fun deletePermissionSet(auth: Authentication, id: Long, permissionSetId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val site = service.get(id) ?: return@checkPermission null
            logger.traceDelete(auth) { service.deletePermissionSet(accountService.find(auth), site, permissionSetId) }
        }

    fun getAccounts(auth: Authentication, id: Long, permissionSetId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findPermissionSet(id, permissionSetId)?.let { findAccounts(it) } }

    fun assignAccount(auth: Authentication, id: Long, permissionSetId: Long, accountId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val account = accountService.get(accountId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_ACCOUNT_ADDED, permissionSetId.toString(), accountId) {
                permissionSetService.assign(permissionSet, account)
                permissionSet
            }
            findAccounts(permissionSet)
        }

    fun revokeAccount(auth: Authentication, id: Long, permissionSetId: Long, accountId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val account = accountService.get(accountId) ?: return@checkPermission null
            val groups = groupService.getProvidingGroups(permissionSet)[accountId].orEmpty()
            if (groups.isNotEmpty()) throw InvalidRequestException("Permission set $permissionSetId is provided by ${groups.joinToString { it.title }}")
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_ACCOUNT_REMOVED, permissionSetId.toString(), accountId) {
                permissionSetService.revoke(permissionSet, account)
                permissionSet
            }
            findAccounts(permissionSet)
        }

    fun getGroups(auth: Authentication, id: Long, permissionSetId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findPermissionSet(id, permissionSetId)?.let { groupService.getByPermissionSet(it) } }

    fun assignGroup(auth: Authentication, id: Long, permissionSetId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_GROUP_ADDED, permissionSetId.toString(), groupId) {
                groupService.assign(group, permissionSet)
                permissionSet
            }
            groupService.getByPermissionSet(permissionSet)
        }

    fun revokeGroup(auth: Authentication, id: Long, permissionSetId: Long, groupId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val permissionSet = findPermissionSet(id, permissionSetId) ?: return@checkPermission null
            val group = groupService.get(groupId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_PERMISSION_GROUP_REMOVED, permissionSetId.toString(), groupId) {
                groupService.revoke(group, permissionSet)
                permissionSet
            }
            groupService.getByPermissionSet(permissionSet)
        }

    private fun findPermissionSet(id: Long, permissionSetId: Long): PermissionSet? {
        val site = service.get(id) ?: return null
        return service.getPermissionSet(site, permissionSetId)
    }

    private fun findAccounts(permissionSet: PermissionSet): List<PermissionSetAccount> {
        val groups = groupService.getProvidingGroups(permissionSet)
        return permissionSetService.getAccounts(permissionSet).map { PermissionSetAccount(accountService.getInfo(it), groups[it.id].orEmpty()) }
    }
}
