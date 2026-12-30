package de.sambalmueslie.openevent.core.module.kids.api

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment

data class KidsService(
    val appointment: Appointment,
    val dayId: Long,
    val children: Int?,
)
