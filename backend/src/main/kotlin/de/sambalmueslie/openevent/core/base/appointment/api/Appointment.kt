package de.sambalmueslie.openevent.core.base.appointment.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDate
import java.time.LocalDateTime

data class Appointment(
    override val id: Long,
    val accountId: Long,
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
    val status: AppointmentStatus,
) : BusinessObject<Long>
