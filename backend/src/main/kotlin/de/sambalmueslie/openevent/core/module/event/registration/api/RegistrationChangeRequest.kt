package de.sambalmueslie.openevent.core.module.event.registration.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings

data class RegistrationChangeRequest(
    val maxGuestAmount: Int,
    val interestedAllowed: Boolean,
    val ticketsEnabled: Boolean,
    val ticketSettings: TicketSettings? = null,
) : BusinessObjectChangeRequest
