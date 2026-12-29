package de.sambalmueslie.openevent.core.module.eventvenue.api

data class SeatHoldRequest(
    val token: String?,
    val seatIds: List<Long>,
    val standing: List<StandingHoldRequest>,
)
