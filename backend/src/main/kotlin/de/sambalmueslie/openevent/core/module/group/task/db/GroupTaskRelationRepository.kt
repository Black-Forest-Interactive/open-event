package de.sambalmueslie.openevent.core.module.group.task.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupTaskRelationRepository : GenericRepository<GroupTaskRelation, Long> {
    fun findByGroupIdOrderByPosition(groupId: Long): List<GroupTaskRelation>
    fun save(relation: GroupTaskRelation): GroupTaskRelation
    fun deleteByGroupId(groupId: Long)
}
