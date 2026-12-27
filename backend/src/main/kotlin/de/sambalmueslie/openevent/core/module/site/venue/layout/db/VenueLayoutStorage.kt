package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlock
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest

interface VenueLayoutStorage : Storage<Long, VenueLayout, VenueLayoutChangeRequest> {
    fun create(request: VenueLayoutChangeRequest, venue: Venue): VenueLayout
    fun get(venue: Venue): List<VenueLayout>
    fun getBlocks(layout: VenueLayout): List<VenueLayoutBlock>
    fun setDefault(layout: VenueLayout): VenueLayout
}
