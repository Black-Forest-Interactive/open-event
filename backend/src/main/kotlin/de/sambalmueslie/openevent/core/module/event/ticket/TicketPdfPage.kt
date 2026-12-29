package de.sambalmueslie.openevent.core.module.event.ticket

data class TicketPdfPage(
    val title: String,
    val name: String,
    val place: String,
    val code: String,
    val qrCode: String,
)
