package de.sambalmueslie.openevent.core.module.eventvenue.api

import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutPlan

data class EventPlaceInfo(
    val seatSelection: SeatSelection,
    val plan: VenueLayoutPlan,
    val occupied: List<OccupiedSeat>,
    val standing: List<StandingAvailability>,
)
