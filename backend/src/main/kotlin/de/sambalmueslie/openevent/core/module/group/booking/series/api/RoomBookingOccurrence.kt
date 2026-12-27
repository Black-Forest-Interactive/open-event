package de.sambalmueslie.openevent.core.module.group.booking.series.api

import java.time.LocalDateTime

data class RoomBookingOccurrence(
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val available: Boolean,
)
