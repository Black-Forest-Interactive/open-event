package de.sambalmueslie.openevent.core.module.eventvenue.api

import de.sambalmueslie.openevent.core.base.address.api.Address
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout

data class EventVenueInfo(
    val venue: Venue,
    val room: Room,
    val site: Site,
    val address: Address,
    val layout: VenueLayout?,
    val capacity: LayoutCapacity?,
    val booking: RoomBooking?,
    val bookingAdopted: Boolean,
    val seatSelection: SeatSelection,
    val placesBooked: Boolean,
    val setupMinutes: Int,
    val teardownMinutes: Int,
)
