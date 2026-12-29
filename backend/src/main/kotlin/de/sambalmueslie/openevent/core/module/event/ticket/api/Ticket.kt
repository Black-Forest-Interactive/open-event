package de.sambalmueslie.openevent.core.module.event.ticket.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDateTime

data class Ticket(
    override val id: Long,
    val registrationId: Long,
    val participantId: Long?,
    val code: String,
    val token: String,
    val name: String,
    val status: TicketStatus,
    val checkedIn: LocalDateTime?,
    val entrance: String,
    val timestamp: LocalDateTime,
    val place: TicketPlace? = null,
) : BusinessObject<Long>
