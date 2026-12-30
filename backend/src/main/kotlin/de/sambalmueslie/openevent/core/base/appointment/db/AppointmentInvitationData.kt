package de.sambalmueslie.openevent.core.base.appointment.db

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import jakarta.persistence.*
import java.time.LocalDateTime

@Suppress("JpaMissingIdInspection")
@Entity(name = "AppointmentInvitation")
@Table(name = "appointment_invitation")
data class AppointmentInvitationData(
    @Column val appointmentId: Long,
    @Column val accountId: Long,
    @Column @Enumerated(EnumType.STRING) val answer: AppointmentAnswer,
    @Column val answered: LocalDateTime?,
    @Column @Enumerated(EnumType.STRING) val reminder: AppointmentReminder,
    @Column val askedAgain: LocalDateTime?,
    @Column val reminded: LocalDateTime?,
    @Column val token: String,
) {
    fun convert() = AppointmentInvitation(appointmentId, accountId, answer, answered, reminder, askedAgain)
}
