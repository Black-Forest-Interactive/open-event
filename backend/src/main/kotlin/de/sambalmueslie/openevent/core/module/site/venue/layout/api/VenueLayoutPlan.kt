package de.sambalmueslie.openevent.core.module.site.venue.layout.api

data class VenueLayoutPlan(
    val layout: VenueLayout,
    val blocks: List<VenueLayoutBlock>,
)
