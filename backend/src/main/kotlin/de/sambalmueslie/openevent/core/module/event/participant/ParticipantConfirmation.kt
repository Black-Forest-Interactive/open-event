package de.sambalmueslie.openevent.core.module.event.participant

import java.time.LocalDateTime

data class ParticipantConfirmation(
    val privacyConfirmed: LocalDateTime?,
    val placesHeld: Boolean,
)
