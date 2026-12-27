package de.sambalmueslie.openevent.core.module.group.booking.series.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import java.time.LocalDate
import java.time.LocalDateTime

data class RoomBookingSeriesChangeRequest(
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val frequency: ScheduleFrequency,
    val validUntil: LocalDate,
) : BusinessObjectChangeRequest
