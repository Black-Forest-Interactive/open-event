package de.sambalmueslie.openevent.gateway.external.ticket

import java.time.LocalDateTime

data class PublicTicketBooking(
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val cancelable: Boolean,
    val sizeChangeable: Boolean,
    val waitingList: Boolean,
    val size: Long,
    val maxSize: Long,
    val tickets: List<PublicTicket>,
)
