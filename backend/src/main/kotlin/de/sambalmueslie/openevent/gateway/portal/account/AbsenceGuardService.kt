package de.sambalmueslie.openevent.gateway.portal.account

import de.sambalmueslie.openevent.core.base.absence.AbsenceService
import de.sambalmueslie.openevent.core.base.absence.api.AbsenceChangeRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class AbsenceGuardService(
    private val service: AbsenceService,
    private val accountService: AccountCrudService,
) {
    companion object {
        private const val PERMISSION_READ = "account.read"
        private const val PERMISSION_WRITE = "account.write"
    }

    fun getUpcoming(auth: Authentication) = auth.checkPermission(PERMISSION_READ) { service.getUpcoming(accountService.find(auth)) }

    fun create(auth: Authentication, request: AbsenceChangeRequest) = auth.checkPermission(PERMISSION_WRITE) { service.create(accountService.find(auth), request) }

    fun delete(auth: Authentication, id: Long) = auth.checkPermission(PERMISSION_WRITE) { service.delete(accountService.find(auth), id) }
}
