package de.sambalmueslie.openevent.core.module.site.venue.layout.api

data class VenueLayoutSeat(
    val id: Long,
    val rowLabel: String,
    val seatNumber: Int,
    val type: VenueLayoutSeatType,
    val posX: Int?,
    val posY: Int?,
)
