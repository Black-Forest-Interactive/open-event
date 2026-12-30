package de.sambalmueslie.openevent.core.module.group.appointment.notification

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.module.group.api.Group

data class GroupAppointmentContent(
    val appointment: Appointment,
    val group: Group,
    val name: String,
    val date: String,
    val place: String,
    val respondUntil: String,
    val link: String,
    val tasks: String = "",
    val answerable: Boolean = false,
) {
    val lines: List<String> get() = appointment.message.lines()
}
