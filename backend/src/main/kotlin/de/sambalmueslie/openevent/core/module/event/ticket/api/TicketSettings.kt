package de.sambalmueslie.openevent.core.module.event.ticket.api

data class TicketSettings(
    val waitingList: Boolean = true,
    val cancelMinutes: Int? = 0,
    val admissionMinutes: Int? = null,
    val maxPerRegistration: Int? = null,
)
