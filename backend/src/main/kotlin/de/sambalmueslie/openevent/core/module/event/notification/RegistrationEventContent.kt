package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.location.api.Location
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantCancelRequest
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration

data class RegistrationEventContent(
    val event: Event,
    val registration: Registration,
    val participant: Participant,
    val location: Location,
    val cancel: ParticipantCancelRequest? = null,
    val removedByHost: Boolean = false,
    val changeLink: String = "",
)
