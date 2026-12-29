package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantStorage
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketAdmission
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketCheckInRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketCheckInResult
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketCheckInStatus
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.module.event.ticket.db.TicketData
import de.sambalmueslie.openevent.core.module.event.ticket.db.TicketRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class TicketCheckInService(
    private val repository: TicketRepository,
    private val participantStorage: ParticipantStorage,
    private val permissions: List<TicketScanPermission>,
    private val placeService: TicketPlaceService,
    private val timeProvider: TimeProvider,
) {

    open fun canScan(event: Event, account: Account): Boolean {
        return event.owner.id == account.id || permissions.any { it.canScan(event, account) }
    }

    open fun getAdmission(registration: Registration): TicketAdmission {
        return TicketAdmission(
            repository.countByRegistrationIdAndStatus(registration.id, TicketStatus.VALID),
            repository.countByRegistrationIdAndStatusAndCheckedInIsNotNull(registration.id, TicketStatus.VALID),
        )
    }

    @Transactional
    open fun checkIn(actor: Account, registration: Registration, request: TicketCheckInRequest): TicketCheckInResult? {
        val entrance = request.entrance.trim()
        if (!TicketService.isValidText(entrance)) throw InvalidRequestException("Provided entrance is invalid")
        repository.lockRegistration(registration.id) ?: return null
        val ticket = find(registration, request.code.trim())
        return when {
            ticket == null -> createResult(registration, TicketCheckInStatus.UNKNOWN, null)
            ticket.status != TicketStatus.VALID -> createResult(registration, TicketCheckInStatus.NOT_VALID, ticket)
            ticket.checkedIn != null -> createResult(registration, TicketCheckInStatus.ALREADY_CHECKED_IN, ticket)
            else -> createResult(registration, TicketCheckInStatus.CHECKED_IN, repository.update(ticket.checkIn(actor.id, entrance, timeProvider.now())))
        }
    }

    @Transactional
    open fun revert(registration: Registration, id: Long): Ticket? {
        repository.lockRegistration(registration.id) ?: return null
        val ticket = repository.findByIdAndRegistrationId(id, registration.id) ?: return null
        if (ticket.status != TicketStatus.VALID) throw InvalidRequestException("Ticket is not valid anymore")
        if (ticket.checkedIn == null) throw InvalidRequestException("Ticket is not checked in")
        return placeService.addPlace(registration.eventId, repository.update(ticket.revertCheckIn(timeProvider.now())).convert(registration.eventId))
    }

    private fun find(registration: Registration, code: String): TicketData? {
        val byToken = repository.findByTokenAndRegistrationId(code, registration.id)
        if (byToken != null) return byToken
        val number = code.uppercase().removePrefix(TicketData.codePrefix(registration.eventId)).toIntOrNull() ?: return null
        return repository.findByRegistrationIdAndNumber(registration.id, number)
    }

    private fun createResult(registration: Registration, status: TicketCheckInStatus, ticket: TicketData?): TicketCheckInResult {
        val participant = ticket?.participantId?.let { id -> participantStorage.get(registration).find { it.id == id } }
        val siblings = participant?.let { repository.findByParticipantIdAndStatusOrderByNumber(it.id, TicketStatus.VALID) } ?: emptyList()
        return TicketCheckInResult(
            status,
            ticket?.let { placeService.addPlace(registration.eventId, it.convert(registration.eventId)) },
            participant?.author?.getTitle() ?: "",
            siblings.indexOfFirst { it.id == ticket?.id } + 1,
            siblings.size,
            getAdmission(registration),
        )
    }
}
