package de.sambalmueslie.openevent.core.base.appointment.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import java.time.LocalDate
import java.time.LocalDateTime

interface AppointmentStorage : Storage<Long, Appointment, AppointmentChangeRequest> {
    fun create(request: AppointmentChangeRequest, account: Account): Appointment
    fun getUpcoming(ids: Set<Long>, from: LocalDateTime): List<Appointment>
    fun getStarting(from: LocalDateTime, to: LocalDateTime): List<Appointment>
    fun getAskAgain(from: LocalDate, to: LocalDate): List<Appointment>
    fun updateStatus(id: Long, status: AppointmentStatus): Appointment
}
