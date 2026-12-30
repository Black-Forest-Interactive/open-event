package de.sambalmueslie.openevent.core.base.appointment.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AppointmentInvitationRepository : GenericRepository<AppointmentInvitationData, Long> {
    fun findByAppointmentIdIn(appointmentIds: Set<Long>): List<AppointmentInvitationData>
    fun findByAppointmentIdAndAccountId(appointmentId: Long, accountId: Long): AppointmentInvitationData?
    fun findByToken(token: String): AppointmentInvitationData?

    fun saveAll(data: List<AppointmentInvitationData>): List<AppointmentInvitationData>
    fun deleteByAppointmentIdAndAccountIdIn(appointmentId: Long, accountIds: Set<Long>)

    @Query("UPDATE appointment_invitation SET answer = :answer, answered = :answered, reminder = :reminder, reminded = NULL WHERE appointment_id = :appointmentId AND account_id = :accountId")
    fun updateAnswer(appointmentId: Long, accountId: Long, answer: String, answered: LocalDateTime?, reminder: String)

    @Query("UPDATE appointment_invitation SET answer = 'OPEN', answered = NULL, reminder = :reminder, asked_again = :asked, reminded = NULL WHERE appointment_id = :appointmentId")
    fun reset(appointmentId: Long, reminder: String, asked: LocalDateTime)

    @Query("UPDATE appointment_invitation SET answer = 'OPEN', answered = NULL WHERE appointment_id = :appointmentId AND answer = 'MAYBE'")
    fun resetMaybe(appointmentId: Long)

    @Query("UPDATE appointment_invitation SET reminder = :reminder WHERE appointment_id = :appointmentId AND answer = 'OPEN'")
    fun updateOpenReminder(appointmentId: Long, reminder: String)

    @Query("UPDATE appointment_invitation SET asked_again = :asked WHERE appointment_id = :appointmentId AND account_id = :accountId AND answer = 'OPEN' AND (asked_again IS NULL OR asked_again < :limit)")
    fun markAsked(appointmentId: Long, accountId: Long, asked: LocalDateTime, limit: LocalDateTime): Long

    @Query("UPDATE appointment_invitation SET reminded = :reminded WHERE appointment_id = :appointmentId AND account_id = :accountId AND reminded IS NULL")
    fun markReminded(appointmentId: Long, accountId: Long, reminded: LocalDateTime): Long
}
