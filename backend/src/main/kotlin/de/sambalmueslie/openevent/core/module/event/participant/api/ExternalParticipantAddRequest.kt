package de.sambalmueslie.openevent.core.module.event.participant.api

data class ExternalParticipantAddRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
    val phone: String,
    val mobile: String,
    val size: Long,
    val privacyConfirmed: Boolean = false,
    val names: List<String> = emptyList(),
    val seatHoldToken: String? = null,
)
