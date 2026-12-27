package de.sambalmueslie.openevent.core.base.schedule.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import java.time.LocalDateTime

data class ScheduleChangeRequest(
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val frequency: ScheduleFrequency,
) : BusinessObjectChangeRequest
