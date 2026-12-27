package de.sambalmueslie.openevent.core.base.schedule.api

import java.time.LocalDateTime

data class ScheduleOccurrence(
    val start: LocalDateTime,
    val finish: LocalDateTime,
)
