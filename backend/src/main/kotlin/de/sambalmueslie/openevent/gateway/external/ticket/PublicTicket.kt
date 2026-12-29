package de.sambalmueslie.openevent.gateway.external.ticket

import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketPlace
data class PublicTicket(
    val id: Long,
    val code: String,
    val name: String,
    val checkedIn: Boolean,
    val place: TicketPlace?,
)
