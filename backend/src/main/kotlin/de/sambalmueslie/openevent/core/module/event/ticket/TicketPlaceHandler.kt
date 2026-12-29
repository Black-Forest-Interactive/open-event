package de.sambalmueslie.openevent.core.module.event.ticket

import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketPlace
import java.time.LocalDateTime

interface TicketPlaceHandler {
    fun claim(registration: Registration, holdToken: String?, amount: Long, required: Boolean, until: LocalDateTime? = null)
    fun isHeld(registration: Registration, holdToken: String): Boolean
    fun issued(registration: Registration, tickets: List<Ticket>, holdToken: String?)
    fun getPlaces(eventId: Long): Map<Long, TicketPlace>?
    fun getReservedPlaces(eventIds: Set<Long>): Map<Long, Long>
    fun returned(ticketIds: Set<Long>)
    fun release(registration: Registration, holdToken: String)
}
