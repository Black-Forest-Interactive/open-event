package de.sambalmueslie.openevent.core.module.group.appointment.api

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment

data class GroupAppointment(
    val appointment: Appointment,
    val groupId: Long,
    val allMembers: Boolean,
    val roomBookingId: Long?,
)
