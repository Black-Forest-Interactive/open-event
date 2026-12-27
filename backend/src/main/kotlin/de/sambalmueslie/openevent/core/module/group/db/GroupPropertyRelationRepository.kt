package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupPropertyRelationRepository : GenericRepository<GroupPropertyRelation, Long> {
    fun existsByPropertyId(propertyId: Long): Boolean
    fun findByGroupId(groupId: Long): List<GroupPropertyRelation>

    fun saveAll(relations: List<GroupPropertyRelation>): List<GroupPropertyRelation>
    fun deleteByGroupId(groupId: Long)
}
