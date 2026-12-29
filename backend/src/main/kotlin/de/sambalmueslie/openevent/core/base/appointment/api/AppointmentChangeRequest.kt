package de.sambalmueslie.openevent.core.base.appointment.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import java.time.LocalDate
import java.time.LocalDateTime

data class AppointmentChangeRequest(
    val title: String,
    val message: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val location: String,
    val needed: Int?,
    val respondUntil: LocalDate?,
    val maybeAllowed: Boolean,
    val askAgain: Boolean,
    val reminder: AppointmentReminder,
) : BusinessObjectChangeRequest
