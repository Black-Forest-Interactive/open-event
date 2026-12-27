package de.sambalmueslie.openevent.core.base.schedule.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Schedule")
@Table(name = "schedule")
data class ScheduleData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var start: LocalDateTime,
    @Column var finish: LocalDateTime,
    @Column @Enumerated(EnumType.STRING) var frequency: ScheduleFrequency,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(request: ScheduleChangeRequest, timestamp: LocalDateTime): ScheduleData {
            return ScheduleData(
                0,
                request.start,
                request.finish,
                request.frequency,
                timestamp
            )
        }
    }

    fun convert(): Schedule {
        return Schedule(id, start, finish, frequency)
    }

    fun update(request: ScheduleChangeRequest, timestamp: LocalDateTime): ScheduleData {
        start = request.start
        finish = request.finish
        frequency = request.frequency
        updated = timestamp
        return this
    }
}
