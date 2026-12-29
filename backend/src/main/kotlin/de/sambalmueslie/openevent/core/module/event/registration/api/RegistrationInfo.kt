package de.sambalmueslie.openevent.core.module.event.registration.api

import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantStatus
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings

data class RegistrationInfo(
    val registration: Registration,
    val participants: List<Participant>,
    val ticketSettings: TicketSettings? = null,
    val heldPlaces: Long = 0,
) {
    fun getFreePlaces() = registration.maxGuestAmount - heldPlaces - participants.filter { it.status == ParticipantStatus.ACCEPTED }.sumOf { it.size }

    fun findTicketLimit() = ticketSettings?.maxPerRegistration?.takeIf { registration.ticketsEnabled }
}
