package de.sambalmueslie.openevent.core.module.site.venue.layout.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class VenueLayoutChangeRequest(
    val name: String,
    val floorUrl: String,
    val floorOpacity: Int?,
    val floorScale: Int?,
    val floorX: Int?,
    val floorY: Int?,
    val blocks: List<VenueLayoutBlockChangeRequest>,
) : BusinessObjectChangeRequest
