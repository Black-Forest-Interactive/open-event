package de.sambalmueslie.openevent.core.base.appointment.db

import de.sambalmueslie.openevent.common.DataObjectConverter
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import io.micronaut.data.model.Page
import jakarta.inject.Singleton

@Singleton
class AppointmentConverter : DataObjectConverter<Appointment, AppointmentData> {
    override fun convert(obj: AppointmentData): Appointment {
        return obj.convert()
    }

    override fun convert(objs: List<AppointmentData>): List<Appointment> {
        return objs.map { convert(it) }
    }

    override fun convert(page: Page<AppointmentData>): Page<Appointment> {
        return page.map { convert(it) }
    }
}
