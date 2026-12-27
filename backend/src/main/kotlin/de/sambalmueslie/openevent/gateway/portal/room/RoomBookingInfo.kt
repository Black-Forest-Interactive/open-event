package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import java.time.LocalDateTime

data class RoomBookingInfo(
    val id: Long,
    val roomId: Long,
    val roomName: String,
    val siteName: String,
    val group: RoomGroupInfo,
    val seriesId: Long?,
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val status: RoomBookingStatus,
    val reason: String,
    val canCancel: Boolean,
)
