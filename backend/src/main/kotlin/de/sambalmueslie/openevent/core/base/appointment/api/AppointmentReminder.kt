package de.sambalmueslie.openevent.core.base.appointment.api

import java.time.Duration
import java.time.LocalDateTime

enum class AppointmentReminder(private val offset: Duration?) {
    NONE(null),
    HOURS_2(Duration.ofHours(2)),
    DAY_1(Duration.ofDays(1)),
    WEEK_1(Duration.ofDays(7));

    fun getDue(start: LocalDateTime): LocalDateTime? = offset?.let { start.minus(it) }
}
