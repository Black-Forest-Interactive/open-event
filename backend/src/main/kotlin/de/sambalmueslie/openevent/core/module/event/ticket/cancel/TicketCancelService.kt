package de.sambalmueslie.openevent.core.module.event.ticket.cancel

import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton

@Singleton
class TicketCancelService(
    private val repository: ParticipantRepository,
    private val registrationService: RegistrationCrudService,
    private val eventService: EventCrudService,
    private val accountService: AccountCrudService,
    private val ticketService: TicketService,
    private val ticketSettingsService: TicketSettingsService,
    private val settingsService: SettingsService,
) {

    fun createLink(registration: Registration, participant: Participant): String? {
        if (ticketSettingsService.get(registration).cancelMinutes == null) return null
        val url = settingsService.getShareUrl().ifBlank { return null }
        val token = repository.findByIdOrNull(participant.id)?.cancelToken ?: return null
        return UriBuilder.of(url).path("ticket").path(token).toString()
    }

    fun get(token: String): TicketCancellation? {
        val participant = repository.findByCancelToken(token) ?: return null
        val account = accountService.get(participant.accountId) ?: return null
        val registration = registrationService.get(participant.registrationId) ?: return null
        val event = eventService.get(registration.eventId) ?: return null
        val cancelable = event.status == EventStatus.ACTIVE && ticketSettingsService.isCancelable(registration)
        return TicketCancellation(account, registration, event, ticketService.getValid(registration, participant.id), cancelable)
    }

    fun cancel(cancellation: TicketCancellation, request: TicketRevokeRequest): TicketCancellation {
        if (!cancellation.cancelable) throw InvalidRequestException("Tickets cannot be canceled anymore")
        val returned = registrationService.returnTickets(cancellation.account, cancellation.registration.id, request).orEmpty().map { it.id }
        return cancellation.copy(tickets = cancellation.tickets.filter { it.id !in returned })
    }
}
