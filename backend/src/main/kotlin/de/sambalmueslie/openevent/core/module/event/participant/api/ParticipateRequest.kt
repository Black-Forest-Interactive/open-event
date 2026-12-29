package de.sambalmueslie.openevent.core.module.event.participant.api


data class ParticipateRequest(
    val size: Long,
    val note: String,
    val privacyConfirmed: Boolean = false,
    val names: List<String> = emptyList(),
    val seatHoldToken: String? = null,
)
