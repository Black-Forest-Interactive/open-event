package de.sambalmueslie.openevent.core.module.event.search.api

data class OwnParticipation(
    val registrationId: Long,
    val status: OwnParticipationStatus,
)
