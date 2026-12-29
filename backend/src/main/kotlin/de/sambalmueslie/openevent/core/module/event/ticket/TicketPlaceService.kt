package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketPlace
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketPlaceType
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import jakarta.inject.Singleton

@Singleton
class TicketPlaceService(private val handlers: List<TicketPlaceHandler>) {

    fun addPlaces(eventId: Long, tickets: List<Ticket>): List<Ticket> {
        if (tickets.isEmpty()) return tickets
        val places = handlers.firstNotNullOfOrNull { it.getPlaces(eventId) } ?: return tickets
        return tickets.map { it.copy(place = places[it.id] ?: getFreePlace(it)) }
    }

    fun addPlace(eventId: Long, ticket: Ticket): Ticket {
        return addPlaces(eventId, listOf(ticket)).single()
    }

    private fun getFreePlace(ticket: Ticket): TicketPlace? {
        return if (ticket.status == TicketStatus.VALID) TicketPlace(TicketPlaceType.FREE, null, "") else null
    }
}
