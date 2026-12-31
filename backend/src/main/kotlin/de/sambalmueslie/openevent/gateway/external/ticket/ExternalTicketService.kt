package de.sambalmueslie.openevent.gateway.external.ticket

import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.cancel.TicketCancelService
import de.sambalmueslie.openevent.core.module.event.ticket.cancel.TicketCancellation
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import jakarta.inject.Singleton

@Singleton
class ExternalTicketService(
    private val service: TicketCancelService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    private val logger = audit.getLogger("EXTERNAL Ticket API")

    fun get(token: String): PublicTicketBooking? = service.get(token)?.convert()

    fun changeSize(token: String, size: Long): PublicTicketBooking? {
        val cancellation = service.get(token) ?: return null
        val result = service.changeSize(cancellation, size).convert()
        val actor = accountService.getInfo(cancellation.account)
        val action = if (size == 0L) AuditAction.REGISTRATION_PARTICIPANT_REMOVED else AuditAction.REGISTRATION_PARTICIPANT_CHANGED
        logger.trace(actor.email.ifBlank { actor.name }, action, cancellation.registration.id.toString(), size)
        return result
    }

    fun cancel(token: String, request: TicketRevokeRequest): PublicTicketBooking? {
        val cancellation = service.get(token) ?: return null
        val result = service.cancel(cancellation, request).convert()
        val actor = accountService.getInfo(cancellation.account)
        logger.trace(actor.email.ifBlank { actor.name }, AuditAction.REGISTRATION_TICKET_RETURNED, cancellation.registration.id.toString(), request)
        return result
    }

    private fun TicketCancellation.convert() =
        PublicTicketBooking(event.title, event.start, event.finish, cancelable, sizeChangeable, participant.waitingList, size, maxSize, tickets.map { PublicTicket(it.id, it.code, it.name, it.checkedIn != null, it.place) })
}
