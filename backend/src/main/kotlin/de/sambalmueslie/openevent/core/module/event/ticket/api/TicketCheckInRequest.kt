package de.sambalmueslie.openevent.core.module.event.ticket.api

data class TicketCheckInRequest(
    val code: String,
    val entrance: String = "",
)
