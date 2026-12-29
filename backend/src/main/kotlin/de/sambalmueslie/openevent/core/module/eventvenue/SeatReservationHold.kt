package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservation

data class SeatReservationHold(
    val reservation: SeatReservation,
    val token: String,
)
