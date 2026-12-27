package de.sambalmueslie.openevent.core.module.event.registration.api

import de.sambalmueslie.openevent.core.module.event.participant.api.Participant

data class RegistrationInfo(
    val registration: Registration,
    val participants: List<Participant>,
)
