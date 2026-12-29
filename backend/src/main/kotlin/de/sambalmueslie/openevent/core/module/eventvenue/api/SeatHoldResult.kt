package de.sambalmueslie.openevent.core.module.eventvenue.api

data class SeatHoldResult(
    val hold: SeatHold?,
    val unavailableSeatIds: Set<Long>,
    val unavailableBlockIds: Set<Long>,
)
