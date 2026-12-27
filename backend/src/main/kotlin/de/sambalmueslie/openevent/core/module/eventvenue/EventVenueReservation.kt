package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking

data class EventVenueReservation(
    val booking: RoomBooking,
    val adopted: Boolean,
)
