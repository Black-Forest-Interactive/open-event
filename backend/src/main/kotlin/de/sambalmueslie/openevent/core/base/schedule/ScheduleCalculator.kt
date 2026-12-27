package de.sambalmueslie.openevent.core.base.schedule

import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import jakarta.inject.Singleton
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

@Singleton
class ScheduleCalculator {

    fun getNext(schedule: Schedule, from: LocalDateTime, count: Int): List<ScheduleOccurrence> {
        val duration = Duration.between(schedule.start, schedule.finish)
        return getDates(schedule, from.toLocalDate())
            .map { it.atTime(schedule.start.toLocalTime()) }
            .filter { !it.isBefore(from) }
            .take(count)
            .map { ScheduleOccurrence(it, it.plus(duration)) }
            .toList()
    }

    private fun getDates(schedule: Schedule, from: LocalDate): Sequence<LocalDate> {
        val first = schedule.start.toLocalDate()
        return when (schedule.frequency) {
            ScheduleFrequency.WEEKLY -> everyWeeks(first, from, 1)
            ScheduleFrequency.BIWEEKLY -> everyWeeks(first, from, 2)
            ScheduleFrequency.MONTHLY -> everyMonth(first, from)
        }
    }

    private fun everyWeeks(first: LocalDate, from: LocalDate, interval: Long): Sequence<LocalDate> {
        val skipped = ChronoUnit.WEEKS.between(first, from).coerceAtLeast(0) / interval
        return generateSequence(first.plusWeeks(skipped * interval)) { it.plusWeeks(interval) }
    }

    private fun everyMonth(first: LocalDate, from: LocalDate): Sequence<LocalDate> {
        val week = (first.dayOfMonth - 1) / 7 + 1
        val adjuster = if (week == 5) TemporalAdjusters.lastInMonth(first.dayOfWeek)
        else TemporalAdjusters.dayOfWeekInMonth(week, first.dayOfWeek)

        val month = maxOf(YearMonth.from(first), YearMonth.from(from))
        return generateSequence(month) { it.plusMonths(1) }.map { it.atDay(1).with(adjuster) }
    }
}
