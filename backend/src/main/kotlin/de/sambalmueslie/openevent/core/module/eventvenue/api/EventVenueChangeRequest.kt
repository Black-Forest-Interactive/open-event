package de.sambalmueslie.openevent.core.module.eventvenue.api

data class EventVenueChangeRequest(
    val venueId: Long,
    val layoutId: Long?,
    val groupId: Long?,
    val seatSelection: SeatSelection? = null,
    val setupMinutes: Int? = null,
    val teardownMinutes: Int? = null,
)
