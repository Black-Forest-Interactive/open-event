package de.sambalmueslie.openevent.core.module.eventvenue.api

data class OccupiedSeat(
    val seatId: Long,
    val state: SeatState,
)
