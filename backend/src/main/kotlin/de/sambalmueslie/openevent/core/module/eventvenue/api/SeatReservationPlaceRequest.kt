package de.sambalmueslie.openevent.core.module.eventvenue.api

data class SeatReservationPlaceRequest(
    val seatIds: List<Long>,
    val standing: List<StandingHoldRequest>,
)
