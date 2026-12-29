package de.sambalmueslie.openevent.core.module.event.ticket.api

data class TicketRevokeRequest(
    val ticketIds: Set<Long>
)
