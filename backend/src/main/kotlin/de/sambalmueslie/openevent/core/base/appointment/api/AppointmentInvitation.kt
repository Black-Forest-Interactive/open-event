package de.sambalmueslie.openevent.core.base.appointment.api

import java.time.LocalDateTime

data class AppointmentInvitation(
    val appointmentId: Long,
    val accountId: Long,
    val answer: AppointmentAnswer,
    val answered: LocalDateTime?,
    val reminder: AppointmentReminder,
    val asked: LocalDateTime? = null,
)
