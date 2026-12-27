package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingOccurrence
import java.time.LocalDateTime

data class RoomRequestInfo(
    val bookingId: Long,
    val seriesId: Long?,
    val roomId: Long,
    val roomName: String,
    val siteName: String,
    val group: RoomGroupInfo,
    val requestedBy: String,
    val title: String,
    val created: LocalDateTime,
    val expires: LocalDateTime,
    val occurrences: List<RoomBookingOccurrence>,
)
