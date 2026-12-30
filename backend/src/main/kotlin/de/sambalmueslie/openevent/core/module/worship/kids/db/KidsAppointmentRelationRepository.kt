package de.sambalmueslie.openevent.core.module.worship.kids.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsAppointmentRelationRepository : GenericRepository<KidsAppointmentRelation, Long> {
    fun findByDayIdIn(dayIds: Set<Long>): List<KidsAppointmentRelation>
    fun findByAppointmentIdIn(appointmentIds: Set<Long>): List<KidsAppointmentRelation>
    fun save(relation: KidsAppointmentRelation): KidsAppointmentRelation
    fun update(relation: KidsAppointmentRelation): KidsAppointmentRelation
}
