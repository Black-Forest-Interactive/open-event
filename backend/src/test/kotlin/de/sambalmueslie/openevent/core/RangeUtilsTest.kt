package de.sambalmueslie.openevent.core

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class RangeUtilsTest {

    @Test
    fun usesTheCalendarYearAtTheTurnOfTheYear() {
        val date = LocalDateTime.of(2026, 12, 29, 14, 30)
        assertTrue(formatTimestamp(date).endsWith("2026 14:30"))
        assertTrue(formatRange(date, date.plusHours(1)).contains("2026"))
    }
}
