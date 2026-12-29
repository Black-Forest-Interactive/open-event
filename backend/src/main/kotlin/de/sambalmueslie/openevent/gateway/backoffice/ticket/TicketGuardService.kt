package de.sambalmueslie.openevent.gateway.backoffice.ticket

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class TicketGuardService(
    private val service: TicketService,
    private val registrationService: RegistrationCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_ADMIN = "registration.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Ticket API")

    fun getAll(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { registrationService.get(id)?.let { registration -> service.get(registration).map { it.withoutToken() } } }

    fun revokeTickets(auth: Authentication, id: Long, request: TicketRevokeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            logger.traceAction(auth, AuditAction.REGISTRATION_TICKET_RETURNED, id.toString(), request) {
                registrationService.revokeTickets(accountService.find(auth), id, request)?.map { it.withoutToken() }
            }
        }

    private fun Ticket.withoutToken() = copy(token = "")
}
