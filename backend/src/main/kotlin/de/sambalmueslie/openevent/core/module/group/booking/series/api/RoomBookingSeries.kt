package de.sambalmueslie.openevent.core.module.group.booking.series.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDate
import java.time.LocalDateTime

data class RoomBookingSeries(
    override val id: Long,
    val roomId: Long,
    val groupId: Long,
    val accountId: Long,
    val scheduleId: Long,
    val title: String,
    val validUntil: LocalDate,
    val created: LocalDateTime,
) : BusinessObject<Long>
