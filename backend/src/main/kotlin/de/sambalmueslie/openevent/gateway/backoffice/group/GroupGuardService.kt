package de.sambalmueslie.openevent.gateway.backoffice.group

import de.sambalmueslie.openevent.core.account.AccountCrudService
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.group.GroupCrudService
import de.sambalmueslie.openevent.core.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.member.api.Member
import de.sambalmueslie.openevent.core.search.SearchService
import de.sambalmueslie.openevent.core.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupGuardService(
    private val service: GroupCrudService,
    private val searchService: SearchService,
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
        auth.checkPermission(PERMISSION_ADMIN) { searchService.searchGroups(accountService.getSystemAccount(), request, pageable) }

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
}
