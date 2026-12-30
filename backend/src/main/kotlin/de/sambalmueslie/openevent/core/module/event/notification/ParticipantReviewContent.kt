package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.api.Participant

data class ParticipantReviewContent(
    val event: Event,
    val participant: Participant,
    val link: String,
)
