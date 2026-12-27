package de.sambalmueslie.openevent.core.module.event

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface EventReservation {
    fun move(actor: Account, event: Event, request: EventChangeRequest)
    fun release(actor: Account, event: Event)
}
