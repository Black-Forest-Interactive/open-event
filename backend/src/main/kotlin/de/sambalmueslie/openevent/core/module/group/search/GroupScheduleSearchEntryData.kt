package de.sambalmueslie.openevent.core.module.group.search

import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.platform.search.common.DateTimeSerializer
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDateTime

@Serializable
data class GroupScheduleSearchEntryData(
    var id: Long,
    @Serializable(with = DateTimeSerializer::class) var start: LocalDateTime,
    @Serializable(with = DateTimeSerializer::class) var finish: LocalDateTime,
    var frequency: ScheduleFrequency,
    var dayOfWeek: DayOfWeek,
    var startHour: Int,
) {
    fun convert(): Schedule {
        return Schedule(id, start, finish, frequency)
    }

    companion object {
        fun create(schedule: Schedule): GroupScheduleSearchEntryData {
            return GroupScheduleSearchEntryData(
                schedule.id,
                schedule.start,
                schedule.finish,
                schedule.frequency,
                schedule.start.dayOfWeek,
                schedule.start.hour,
            )
        }
    }
}
