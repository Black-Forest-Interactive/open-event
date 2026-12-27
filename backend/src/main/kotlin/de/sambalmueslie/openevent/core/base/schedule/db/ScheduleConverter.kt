package de.sambalmueslie.openevent.core.base.schedule.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class ScheduleConverter : DataObjectConverter<Schedule, ScheduleData> {
    override fun convert(obj: ScheduleData): Schedule {
        return obj.convert()
    }

    override fun convert(objs: List<ScheduleData>): List<Schedule> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<ScheduleData>): Page<Schedule> {
        return page.map { convert(it) }
    }
}
