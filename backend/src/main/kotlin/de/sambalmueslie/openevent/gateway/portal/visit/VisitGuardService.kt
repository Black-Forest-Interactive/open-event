package de.sambalmueslie.openevent.gateway.portal.visit

import de.sambalmueslie.openevent.core.module.site.visit.SiteVisitService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class VisitGuardService(
    private val service: SiteVisitService,
    private val accountService: AccountCrudService,
) {

    fun visit(auth: Authentication, token: String): VisitInfo? =
        service.visit(accountService.find(auth), token)?.let { VisitInfo(it.name) }
}
