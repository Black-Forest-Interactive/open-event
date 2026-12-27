package de.sambalmueslie.openevent.core.base.schedule

import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ScheduleCalculatorTest {

    private val calculator = ScheduleCalculator()

    private fun at(date: String) = LocalDate.parse(date).atTime(19, 30)
    private fun schedule(first: String, frequency: ScheduleFrequency) = Schedule(1, at(first), at(first).plusHours(2), frequency)
    private fun next(schedule: Schedule, from: LocalDateTime, count: Int = 3) =
        calculator.getNext(schedule, from, count).map { it.start.toLocalDate().toString() }

    @Test
    fun weekly() {
        val schedule = schedule("2026-01-06", ScheduleFrequency.WEEKLY)
        assertEquals(listOf("2026-03-10", "2026-03-17", "2026-03-24"), next(schedule, at("2026-03-05")))
    }

    @Test
    fun biweeklyKeepsRhythmOfFirstOccurrence() {
        val schedule = schedule("2026-01-06", ScheduleFrequency.BIWEEKLY)
        assertEquals(listOf("2026-01-20", "2026-02-03", "2026-02-17"), next(schedule, at("2026-01-07")))
        assertEquals(listOf("2026-02-03", "2026-02-17", "2026-03-03"), next(schedule, at("2026-01-28")))
    }

    @Test
    fun monthlyKeepsWeekdayOfMonth() {
        val schedule = schedule("2026-01-13", ScheduleFrequency.MONTHLY)
        assertEquals(listOf("2026-03-10", "2026-04-14", "2026-05-12"), next(schedule, at("2026-02-11")))
    }

    @Test
    fun monthlyUsesLastWeekdayInsteadOfFifth() {
        val schedule = schedule("2026-03-31", ScheduleFrequency.MONTHLY)
        assertEquals(listOf("2026-03-31", "2026-04-28", "2026-05-26", "2026-06-30"), next(schedule, at("2026-03-01"), 4))
    }

    @Test
    fun nothingBeforeFirstOccurrence() {
        ScheduleFrequency.entries.forEach {
            assertEquals(listOf("2026-01-06"), next(schedule("2026-01-06", it), at("2025-06-01"), 1))
        }
    }

    @Test
    fun startedOccurrenceIsSkipped() {
        val schedule = schedule("2026-01-06", ScheduleFrequency.WEEKLY)
        assertEquals(listOf("2026-01-13"), next(schedule, at("2026-01-13"), 1))
        assertEquals(listOf("2026-01-20"), next(schedule, at("2026-01-13").plusMinutes(1), 1))
    }

    @Test
    fun durationIsKeptOverMidnight() {
        val start = LocalDateTime.of(2026, 1, 6, 23, 0)
        val schedule = Schedule(1, start, start.plusHours(3), ScheduleFrequency.WEEKLY)
        val expected = ScheduleOccurrence(LocalDateTime.of(2026, 1, 13, 23, 0), LocalDateTime.of(2026, 1, 14, 2, 0))
        assertEquals(listOf(expected), calculator.getNext(schedule, start.plusDays(1), 1))
    }
}
