package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupReferenceRelationRepository : GenericRepository<GroupReferenceRelation, Long> {
    fun existsByGroupIdAndReferenceId(groupId: Long, referenceId: Long): Boolean
    fun findByGroupId(groupId: Long): List<GroupReferenceRelation>

    fun save(relation: GroupReferenceRelation): GroupReferenceRelation
    fun deleteByGroupIdAndReferenceId(groupId: Long, referenceId: Long)
    fun deleteByGroupId(groupId: Long)
}
