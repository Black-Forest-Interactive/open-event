package de.sambalmueslie.openevent.core.module.event.registration.api

import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantDetails

data class RegistrationDetails(
    val registration: Registration,
    val participants: List<ParticipantDetails>,
)
