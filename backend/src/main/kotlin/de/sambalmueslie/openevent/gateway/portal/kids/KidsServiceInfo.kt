package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import java.time.LocalDateTime

data class KidsServiceInfo(
    val appointmentId: Long,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val needed: Int?,
    val status: AppointmentStatus,
    val children: Int?,
    val assignments: List<KidsAssignmentInfo>,
)
