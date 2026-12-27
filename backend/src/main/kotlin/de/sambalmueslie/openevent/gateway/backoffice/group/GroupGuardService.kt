package de.sambalmueslie.openevent.gateway.backoffice.group

import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupGuardService(
    private val service: GroupCrudService,
    private val searchOperator: GroupSearchOperator,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "group.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Group API")

    fun get(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.get(id) }

    fun getAll(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_ADMIN) { service.getAll(pageable) }

    fun getMembers(auth: Authentication, id: Long): List<Member> =
        auth.checkPermission(PERMISSION_ADMIN) {
            val group = service.get(id) ?: return@checkPermission emptyList()
            service.getMembers(group)
        }

    fun search(auth: Authentication, request: GroupSearchRequest, pageable: Pageable) =
        auth.checkPermission(PERMISSION_ADMIN) { searchOperator.search(accountService.getSystemAccount(), request, pageable) }

    fun create(auth: Authentication, request: GroupChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.create(accountService.find(auth), request) }
        }

    fun update(auth: Authentication, id: Long, request: GroupChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.update(accountService.find(auth), id, request) }
        }

    fun delete(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceDelete(auth) { service.delete(accountService.find(auth), id) }
        }

    fun getAreas(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_ADMIN) { service.getAreas(pageable) }

    fun getArea(auth: Authentication, areaId: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.getArea(areaId) }

    fun createArea(auth: Authentication, request: AreaChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.createArea(accountService.find(auth), request) }
        }

    fun updateArea(auth: Authentication, areaId: Long, request: AreaChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.updateArea(accountService.find(auth), areaId, request) }
        }

    fun deleteArea(auth: Authentication, areaId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceDelete(auth) { service.deleteArea(accountService.find(auth), areaId) }
        }

    fun getProperties(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_ADMIN) { service.getProperties(pageable) }

    fun getProperty(auth: Authentication, propertyId: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.getProperty(propertyId) }

    fun createProperty(auth: Authentication, request: PropertyChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.createProperty(accountService.find(auth), request) }
        }

    fun updateProperty(auth: Authentication, propertyId: Long, request: PropertyChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.updateProperty(accountService.find(auth), propertyId, request) }
        }

    fun deleteProperty(auth: Authentication, propertyId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceDelete(auth) { service.deleteProperty(accountService.find(auth), propertyId) }
        }

    fun getResponsibilities(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_ADMIN) { service.getResponsibilities(pageable) }

    fun getResponsibility(auth: Authentication, responsibilityId: Long) = auth.checkPermission(PERMISSION_ADMIN) { service.getResponsibility(responsibilityId) }

    fun createResponsibility(auth: Authentication, request: ResponsibilityChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceCreate(auth, request) { service.createResponsibility(accountService.find(auth), request) }
        }

    fun updateResponsibility(auth: Authentication, responsibilityId: Long, request: ResponsibilityChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceUpdate(auth, request) { service.updateResponsibility(accountService.find(auth), responsibilityId, request) }
        }

    fun deleteResponsibility(auth: Authentication, responsibilityId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceDelete(auth) { service.deleteResponsibility(accountService.find(auth), responsibilityId) }
        }
}
