package de.sambalmueslie.openevent.core.module.event.ticket.api

data class TicketCheckInResult(
    val status: TicketCheckInStatus,
    val ticket: Ticket?,
    val bookedBy: String,
    val position: Int,
    val amount: Int,
    val admission: TicketAdmission,
)
