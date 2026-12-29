package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.event.participant.ExternalParticipantService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketContact
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantStatus
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservation
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationPlaceRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationPlaceResult
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class SeatReservationService(
    private val service: SeatReservationCrudService,
    private val registrationService: RegistrationCrudService,
) {

    fun setPlaces(actor: Account, event: Event, id: Long, request: SeatReservationPlaceRequest): SeatReservationPlaceResult? {
        return service.setPlaces(event, id, request, getFreePlaces(event))?.also { updateRegistration(actor, event) }
    }

    fun fill(actor: Account, event: Event, id: Long): SeatReservation? {
        return service.fill(event, id, getFreePlaces(event))?.also { updateRegistration(actor, event) }
    }

    fun delete(actor: Account, event: Event, id: Long): SeatReservation? {
        return service.delete(event, id)?.also { updateRegistration(actor, event) }
    }

    fun issueTickets(actor: Account, event: Event, id: Long, contact: TicketContact): SeatReservation? {
        validate(contact)
        val registration = registrationService.findByEvent(event) ?: return null
        val hold = service.hold(event, id) ?: return null
        try {
            registrationService.issueTickets(actor, registration.id, contact, hold.reservation.places.map { hold.reservation.name }, hold.token)
                ?: throw InvalidRequestException("Tickets cannot be issued")
        } catch (e: Exception) {
            service.release(event, hold)
            throw e
        }
        service.complete(event, hold)
        return hold.reservation
    }

    private fun validate(contact: TicketContact) {
        val names = listOf(contact.firstName, contact.lastName)
        if (names.any { it.isBlank() || !TicketService.isValidText(it) }) throw InvalidRequestException("Name is invalid")
        if (!ExternalParticipantService.isValidEmail(contact.email)) throw InvalidRequestException("Email is invalid")
    }

    private fun getFreePlaces(event: Event): Long {
        val info = registrationService.findInfoByEvent(event) ?: return 0
        val booked = info.participants.filter { it.status == ParticipantStatus.ACCEPTED && !it.waitingList }.sumOf { it.size }
        return info.registration.maxGuestAmount - info.heldPlaces - booked
    }

    private fun updateRegistration(actor: Account, event: Event) {
        val registration = registrationService.findByEvent(event) ?: return
        if (event.status == EventStatus.ACTIVE) registrationService.promoteWaitlisted(actor, registration) else registrationService.refreshSearch(registration)
    }
}
