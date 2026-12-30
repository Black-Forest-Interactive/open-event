package de.sambalmueslie.openevent.gateway.external.appointment

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import java.time.LocalDate
import java.time.LocalDateTime

data class PublicAppointment(
    val title: String,
    val message: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val place: String,
    val groupTitle: String,
    val status: AppointmentStatus,
    val respondUntil: LocalDate?,
    val maybeAllowed: Boolean,
    val answer: AppointmentAnswer,
    val tasks: List<String>,
    val canAnswer: Boolean,
    val program: PublicProgram?,
)
