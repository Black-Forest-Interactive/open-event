package de.sambalmueslie.openevent.core.module.group.appointment.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupAppointmentRelationRepository : GenericRepository<GroupAppointmentRelation, Long> {
    fun findByAppointmentId(appointmentId: Long): GroupAppointmentRelation?
    fun findByGroupId(groupId: Long): List<GroupAppointmentRelation>

    fun findByServiceId(serviceId: Long): List<GroupAppointmentRelation>
    fun findByGroupIdInAndServiceIdIsNotNull(groupIds: Set<Long>): List<GroupAppointmentRelation>
    fun save(relation: GroupAppointmentRelation): GroupAppointmentRelation
    fun update(relation: GroupAppointmentRelation): GroupAppointmentRelation
    fun deleteByGroupId(groupId: Long)
}
