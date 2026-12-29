package de.sambalmueslie.openevent.core.module.eventvenue.api

data class EventVenue(
    val eventId: Long,
    val venueId: Long,
    val layoutId: Long?,
    val bookingId: Long,
    val bookingAdopted: Boolean,
    val seatSelection: SeatSelection,
)
