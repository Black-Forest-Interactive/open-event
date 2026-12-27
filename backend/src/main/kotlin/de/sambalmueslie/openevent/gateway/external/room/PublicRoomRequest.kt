package de.sambalmueslie.openevent.gateway.external.room

import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingOccurrence
import java.time.LocalDateTime

data class PublicRoomRequest(
    val roomName: String,
    val siteName: String,
    val groupTitle: String,
    val requestedBy: String,
    val title: String,
    val status: RoomBookingStatus,
    val reason: String,
    val expires: LocalDateTime,
    val occurrences: List<RoomBookingOccurrence>,
)
