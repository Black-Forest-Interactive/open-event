package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupReferenceRelationRepository : GenericRepository<GroupReferenceRelation, Long> {
    fun existsByGroupIdAndReferenceId(groupId: Long, referenceId: Long): Boolean
    fun findByGroupIdOrderByPosition(groupId: Long): List<GroupReferenceRelation>

    fun save(relation: GroupReferenceRelation): GroupReferenceRelation

    @Query("UPDATE group_reference SET position = :position WHERE group_id = :groupId AND reference_id = :referenceId")
    fun updatePosition(groupId: Long, referenceId: Long, position: Int)

    fun deleteByGroupIdAndReferenceId(groupId: Long, referenceId: Long)
    fun deleteByGroupId(groupId: Long)
}
