package de.sambalmueslie.openevent.core.base.schedule

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import de.sambalmueslie.openevent.core.base.schedule.db.ScheduleStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDateTime

@Singleton
class ScheduleCrudService(
    storage: ScheduleStorage,
    private val calculator: ScheduleCalculator,
) : BaseCrudService<Long, Schedule, ScheduleChangeRequest, ScheduleChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(ScheduleCrudService::class.java)
    }

    fun getNext(schedule: Schedule, from: LocalDateTime, count: Int): List<ScheduleOccurrence> {
        return calculator.getNext(schedule, from, count)
    }

    override fun isValid(request: ScheduleChangeRequest) {
        if (!request.finish.isAfter(request.start)) throw InvalidRequestException("Finish must be after start")
    }
}
