package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import java.time.LocalDate
import java.time.LocalDateTime

data class KidsPollServiceInfo(
    val dayId: Long,
    val date: LocalDate,
    val theme: String,
    val appointmentId: Long,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val needed: Int?,
    val respondUntil: LocalDate?,
    val ownAnswer: AppointmentAnswer?,
    val canAnswer: Boolean,
    val ownAssigned: Boolean,
    val ownAbsent: Boolean,
    val asked: Boolean,
    val answers: List<KidsPollAnswerInfo>,
)
