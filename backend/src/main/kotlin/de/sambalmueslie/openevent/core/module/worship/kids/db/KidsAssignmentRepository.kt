package de.sambalmueslie.openevent.core.module.worship.kids.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsAssignmentRepository : GenericRepository<KidsAssignmentData, Long> {
    fun findByAppointmentIdInOrderById(appointmentIds: Set<Long>): List<KidsAssignmentData>
    fun save(data: KidsAssignmentData): KidsAssignmentData
    fun deleteById(id: Long)
    fun deleteByAppointmentIdInAndAccountId(appointmentIds: Set<Long>, accountId: Long)

    @Query("UPDATE kids_assignment SET notified = :now WHERE id = :id AND notified IS NULL")
    fun markNotified(id: Long, now: LocalDateTime): Long

    @Query("UPDATE kids_assignment SET reminded = :now, notified = COALESCE(notified, :now) WHERE id = :id AND reminded IS NULL")
    fun markReminded(id: Long, now: LocalDateTime): Long
}
