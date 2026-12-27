package de.sambalmueslie.openevent.core.base.schedule.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDateTime

data class Schedule(
    override val id: Long,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val frequency: ScheduleFrequency,
) : BusinessObject<Long>
