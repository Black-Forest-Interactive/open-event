package de.sambalmueslie.openevent.core.module.eventvenue.api

data class SeatReservationPlaceResult(
    val reservation: SeatReservation,
    val unavailableSeatIds: Set<Long>,
    val unavailableBlockIds: Set<Long>,
)
