package de.sambalmueslie.openevent.core.base.appointment.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(name = "Appointment")
@Table(name = "appointment")
data class AppointmentData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var accountId: Long,
    @Column var title: String,
    @Column var message: String,
    @Column var start: LocalDateTime,
    @Column var finish: LocalDateTime,
    @Column var location: String,
    @Column var needed: Int?,
    @Column var respondUntil: LocalDate?,
    @Column var maybeAllowed: Boolean,
    @Column var askAgain: Boolean,
    @Column @Enumerated(EnumType.STRING) var reminder: AppointmentReminder,
    @Column @Enumerated(EnumType.STRING) var status: AppointmentStatus,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(account: Account, request: AppointmentChangeRequest, timestamp: LocalDateTime): AppointmentData {
            return AppointmentData(
                0,
                account.id,
                request.title,
                request.message,
                request.start,
                request.finish,
                request.location,
                request.needed,
                request.respondUntil,
                request.maybeAllowed,
                request.askAgain,
                request.reminder,
                AppointmentStatus.ACTIVE,
                timestamp
            )
        }
    }

    fun convert(): Appointment {
        return Appointment(id, accountId, title, message, start, finish, location, needed, respondUntil, maybeAllowed, askAgain, reminder, status)
    }

    fun update(request: AppointmentChangeRequest, timestamp: LocalDateTime): AppointmentData {
        title = request.title
        message = request.message
        start = request.start
        finish = request.finish
        location = request.location
        needed = request.needed
        respondUntil = request.respondUntil
        maybeAllowed = request.maybeAllowed
        askAgain = request.askAgain
        reminder = request.reminder
        updated = timestamp
        return this
    }

    fun update(status: AppointmentStatus, timestamp: LocalDateTime): AppointmentData {
        this.status = status
        updated = timestamp
        return this
    }
}
