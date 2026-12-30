package de.sambalmueslie.openevent.core.module.group.assignment.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupAssignmentRelationRepository : GenericRepository<GroupAssignmentRelation, Long> {
    fun findByAppointmentIdIn(appointmentIds: Set<Long>): List<GroupAssignmentRelation>
    fun save(relation: GroupAssignmentRelation): GroupAssignmentRelation
    fun deleteByAppointmentIdAndAccountIdIn(appointmentId: Long, accountIds: Set<Long>)
    fun deleteByAppointmentIdAndResponsibilityIdIn(appointmentId: Long, responsibilityIds: Set<Long>)
}
