package de.sambalmueslie.openevent.core.module.event.ticket.cancel

import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.registration.api.RegistrationInfo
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
        if (registration.ticketsEnabled && !participant.waitingList && ticketSettingsService.get(registration).cancelMinutes == null) return null
        val url = settingsService.getShareUrl().ifBlank { return null }
        val token = repository.findByIdOrNull(participant.id)?.cancelToken ?: return null
        return UriBuilder.of(url).path("ticket").path(token).toString()
    }

    fun get(token: String): TicketCancellation? {
        val data = repository.findByCancelToken(token) ?: return null
        val account = accountService.get(data.accountId) ?: return null
        val registration = registrationService.get(data.registrationId) ?: return null
        val info = registrationService.getInfo(registration.id) ?: return null
        val participant = info.participants.find { it.id == data.id } ?: return null
        val event = eventService.get(registration.eventId) ?: return null
        val cancelable = event.status == EventStatus.ACTIVE && isChangeable(registration, participant, event)
        return TicketCancellation(account, registration, event, ticketService.getValid(registration, participant.id), cancelable, participant, participant.size, getMaxSize(info, participant))
    }

    fun changeSize(cancellation: TicketCancellation, size: Long): TicketCancellation {
        if (!cancellation.cancelable || !cancellation.sizeChangeable) throw InvalidRequestException("Registration cannot be changed anymore")
        if (size !in 0..cancellation.maxSize) throw InvalidRequestException("Size must be between 0 and ${cancellation.maxSize}")
        val (account, registration) = cancellation
        if (size == 0L) {
            registrationService.removeParticipant(account, registration.id, account)
            return cancellation.copy(size = 0)
        }
        val participant = registrationService.changeParticipant(account, registration.id, account, ParticipateRequest(size, cancellation.participant.note))?.participant
        return if (participant == null) cancellation else cancellation.copy(participant = participant, size = participant.size)
    }

    private fun isChangeable(registration: Registration, participant: Participant, event: Event): Boolean {
        return if (registration.ticketsEnabled && !participant.waitingList) ticketSettingsService.isCancelable(registration) else ticketSettingsService.isBeforeStart(event)
    }

    private fun getMaxSize(info: RegistrationInfo, participant: Participant): Long {
        if (info.registration.ticketsEnabled) return participant.size
        val limit = minOf(ticketSettingsService.getMaxSize(info.registration), info.registration.maxGuestAmount).toLong()
        val available = if (participant.waitingList) limit else minOf(limit, participant.size + info.getFreePlaces())
        return maxOf(participant.size, available)
    }

    fun cancel(cancellation: TicketCancellation, request: TicketRevokeRequest): TicketCancellation {
        if (!cancellation.cancelable) throw InvalidRequestException("Tickets cannot be canceled anymore")
        val returned = registrationService.returnTickets(cancellation.account, cancellation.registration.id, request).orEmpty().map { it.id }
        return cancellation.copy(tickets = cancellation.tickets.filter { it.id !in returned })
    }
}
