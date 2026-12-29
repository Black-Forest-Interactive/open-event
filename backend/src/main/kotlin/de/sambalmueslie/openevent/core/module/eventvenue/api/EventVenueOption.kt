package de.sambalmueslie.openevent.core.module.eventvenue.api

import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout

data class EventVenueOption(
    val venue: Venue,
    val room: Room,
    val site: Site,
    val address: Address,
    val layouts: List<VenueLayout>,
    val capacities: List<LayoutCapacity>,
    val groups: List<Group>,
)
