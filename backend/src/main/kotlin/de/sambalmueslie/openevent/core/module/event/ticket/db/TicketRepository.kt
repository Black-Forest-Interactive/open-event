package de.sambalmueslie.openevent.core.module.event.ticket.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface TicketRepository : DataObjectRepository<Long, TicketData> {
    fun countByRegistrationIdAndStatus(registrationId: Long, status: TicketStatus): Long
    fun countByRegistrationIdAndStatusAndCheckedInIsNotNull(registrationId: Long, status: TicketStatus): Long
    fun countByParticipantIdAndStatusAndCheckedInIsNotNull(participantId: Long, status: TicketStatus): Long
    fun existsByRegistrationId(registrationId: Long): Boolean
    fun findByIdAndRegistrationId(id: Long, registrationId: Long): TicketData?
    fun findByRegistrationIdOrderByNumber(registrationId: Long): List<TicketData>
    fun findByRegistrationIdAndStatusOrderByNumber(registrationId: Long, status: TicketStatus): List<TicketData>
    fun findByRegistrationIdAndNumber(registrationId: Long, number: Int): TicketData?
    fun findByTokenAndRegistrationId(token: String, registrationId: Long): TicketData?
    fun findByParticipantIdAndStatusOrderByNumber(participantId: Long, status: TicketStatus): List<TicketData>
    fun findMaxNumberByRegistrationId(registrationId: Long): Int?

    @Query("SELECT r.event_id FROM ticket t INNER JOIN participant p ON p.id = t.participant_id INNER JOIN registration r ON r.id = t.registration_id WHERE t.status = 'VALID' AND p.account_id = :accountId AND r.event_id IN (:eventIds)")
    fun findEventIdsOfOwnTickets(accountId: Long, eventIds: Set<Long>): List<Long>

    @Query("SELECT id FROM registration WHERE id = :registrationId FOR UPDATE")
    fun lockRegistration(registrationId: Long): Long?
}
