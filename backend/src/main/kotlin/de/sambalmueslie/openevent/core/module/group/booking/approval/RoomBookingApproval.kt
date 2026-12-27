package de.sambalmueslie.openevent.core.module.group.booking.approval

import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account

data class RoomBookingApproval(
    val account: Account,
    val site: Site,
    val room: Room,
    val bookings: List<RoomBooking>,
)
