package de.sambalmueslie.openevent.core.module.eventvenue.api

import java.time.LocalDateTime

data class SeatHold(
    val token: String,
    val expires: LocalDateTime,
    val secondsLeft: Long,
    val places: List<HeldPlace>,
)
