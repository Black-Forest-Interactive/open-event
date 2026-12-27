package de.sambalmueslie.openevent.core.module.group.booking.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDateTime

data class RoomBooking(
    override val id: Long,
    val roomId: Long,
    val groupId: Long,
    val accountId: Long,
    val seriesId: Long?,
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val status: RoomBookingStatus,
    val reason: String,
    val created: LocalDateTime,
) : BusinessObject<Long>
