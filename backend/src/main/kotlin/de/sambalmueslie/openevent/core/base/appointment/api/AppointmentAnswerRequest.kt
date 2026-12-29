package de.sambalmueslie.openevent.core.base.appointment.api

data class AppointmentAnswerRequest(
    val answer: AppointmentAnswer,
    val reminder: AppointmentReminder?,
)
