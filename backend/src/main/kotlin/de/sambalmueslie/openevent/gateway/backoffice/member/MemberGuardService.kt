package de.sambalmueslie.openevent.gateway.backoffice.member

import de.sambalmueslie.openevent.core.account.AccountCrudService
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.search.SearchService
import de.sambalmueslie.openevent.core.search.api.MemberSearchRequest
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class MemberGuardService(
    private val searchService: SearchService,
    private val accountService: AccountCrudService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "group.admin"
    }

    fun search(auth: Authentication, request: MemberSearchRequest, pageable: Pageable) =
        auth.checkPermission(PERMISSION_ADMIN) { searchService.searchMembers(accountService.getSystemAccount(), request, pageable) }
}
