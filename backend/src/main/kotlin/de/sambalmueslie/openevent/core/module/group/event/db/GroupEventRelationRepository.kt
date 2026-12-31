package de.sambalmueslie.openevent.core.module.group.event.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupEventRelationRepository : GenericRepository<GroupEventRelation, Long> {
    fun findByEventId(eventId: Long): GroupEventRelation?
    fun findByGroupId(groupId: Long): List<GroupEventRelation>
    fun save(relation: GroupEventRelation): GroupEventRelation
    fun deleteByEventId(eventId: Long)
}
