package de.sambalmueslie.openevent.gateway.backoffice.member

import de.sambalmueslie.openevent.core.account.AccountCrudService
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.search.api.MemberSearchRequest
import de.sambalmueslie.openevent.core.search.member.MemberSearchOperator
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class MemberGuardService(
    private val searchOperator: MemberSearchOperator,
    private val accountService: AccountCrudService,
) {
    companion object {
        private const val PERMISSION_ADMIN = "group.admin"
    }

    fun search(auth: Authentication, request: MemberSearchRequest, pageable: Pageable) =
        auth.checkPermission(PERMISSION_ADMIN) { searchOperator.search(accountService.getSystemAccount(), request, pageable) }
}
