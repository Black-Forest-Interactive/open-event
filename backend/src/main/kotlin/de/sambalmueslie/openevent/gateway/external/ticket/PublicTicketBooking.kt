package de.sambalmueslie.openevent.gateway.external.ticket

import java.time.LocalDateTime

data class PublicTicketBooking(
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val cancelable: Boolean,
    val tickets: List<PublicTicket>,
)
