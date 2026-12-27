package de.sambalmueslie.openevent.core.base.schedule

import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class ScheduleCrudServiceTest {

    private val service = ScheduleCrudService(mockk(), ScheduleCalculator())
    private val start = LocalDateTime.of(2026, 1, 6, 19, 30)
    private val request = ScheduleChangeRequest(start, start.plusHours(2), ScheduleFrequency.WEEKLY)

    @Test
    fun finishHasToBeAfterStart() {
        service.isValid(request)
        assertThrows(InvalidRequestException::class.java) { service.isValid(request.copy(finish = start)) }
        assertThrows(InvalidRequestException::class.java) { service.isValid(request.copy(finish = start.minusHours(1))) }
    }
}
