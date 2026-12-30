package de.sambalmueslie.openevent.gateway.external.kids

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import java.time.LocalDate
import java.time.LocalDateTime

data class PublicKidsPollService(
    val appointmentId: Long,
    val dayId: Long,
    val theme: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val needed: Int?,
    val accepted: Int,
    val respondUntil: LocalDate?,
    val answer: AppointmentAnswer?,
    val absent: Boolean,
    val assigned: Boolean,
    val task: String?,
    val canAnswer: Boolean,
)
