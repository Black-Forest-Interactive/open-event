package de.sambalmueslie.openevent.core.module.eventvenue.api

data class EventVenueChangeRequest(
    val venueId: Long,
    val layoutId: Long?,
    val groupId: Long?,
    val seatSelection: SeatSelection? = null,
)
