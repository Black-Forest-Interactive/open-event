package de.sambalmueslie.openevent.core.module.group.booking.notification

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room

data class RoomBookingContent(
    val room: Room,
    val site: Site,
    val group: Group,
    val name: String,
    val title: String,
    val reason: String,
    val dates: List<String>,
    val occupiedDates: List<String>,
    val expires: String,
    val link: String = "",
)
