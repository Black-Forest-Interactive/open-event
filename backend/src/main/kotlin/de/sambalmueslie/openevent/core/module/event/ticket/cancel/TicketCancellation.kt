package de.sambalmueslie.openevent.core.module.event.ticket.cancel

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.platform.account.api.Account

data class TicketCancellation(
    val account: Account,
    val registration: Registration,
    val event: Event,
    val tickets: List<Ticket>,
    val cancelable: Boolean,
)
