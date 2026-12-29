package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant

data class TicketContent(
    val event: Event,
    val participant: Participant,
    val location: Location,
    val amount: Int,
    val admission: String,
    val cancelLink: String,
    val places: String = "",
)
