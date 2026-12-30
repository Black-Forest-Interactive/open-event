package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import java.time.LocalDate
import java.time.LocalDateTime

data class KidsStaffingInfo(
    val groupId: Long,
    val dayId: Long,
    val date: LocalDate,
    val appointmentId: Long,
    val start: LocalDateTime,
    val status: AppointmentStatus,
    val needed: Int?,
    val assigned: Int,
    val available: Int,
)
