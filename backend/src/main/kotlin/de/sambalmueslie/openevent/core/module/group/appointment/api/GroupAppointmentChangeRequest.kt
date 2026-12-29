package de.sambalmueslie.openevent.core.module.group.appointment.api

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest

data class GroupAppointmentChangeRequest(
    val appointment: AppointmentChangeRequest,
    val allMembers: Boolean,
    val accountIds: Set<Long>,
    val roomId: Long?,
)
