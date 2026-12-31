package de.sambalmueslie.openevent.core.module.eventvenue.api

import java.time.LocalDateTime

data class EventVenue(
    val eventId: Long,
    val venueId: Long,
    val layoutId: Long?,
    val bookingId: Long,
    val bookingAdopted: Boolean,
    val seatSelection: SeatSelection,
    val setupMinutes: Int,
    val teardownMinutes: Int,
) {
    fun getSlot(start: LocalDateTime, finish: LocalDateTime) = BookingSlot.create(start, finish, setupMinutes, teardownMinutes)
}
