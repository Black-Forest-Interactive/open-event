package de.sambalmueslie.openevent.core.module.site.venue.layout.api

import de.sambalmueslie.openevent.common.BusinessObject

data class VenueLayout(
    override val id: Long,
    val venueId: Long,
    val name: String,
    val defaultLayout: Boolean,
    val floorUrl: String,
    val floorOpacity: Int?,
    val floorScale: Int?,
    val floorX: Int?,
    val floorY: Int?,
) : BusinessObject<Long>
