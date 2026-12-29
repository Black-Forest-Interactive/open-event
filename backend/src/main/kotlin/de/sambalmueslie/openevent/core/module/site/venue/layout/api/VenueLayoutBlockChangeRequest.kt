package de.sambalmueslie.openevent.core.module.site.venue.layout.api

data class VenueLayoutBlockChangeRequest(
    val id: Long?,
    val type: VenueLayoutBlockType,
    val name: String,
    val capacity: Int?,
    val accessible: Boolean,
    val posX: Int?,
    val posY: Int?,
    val rotation: Int,
    val seats: List<VenueLayoutSeatChangeRequest>,
    val width: Int? = null,
    val height: Int? = null,
)
