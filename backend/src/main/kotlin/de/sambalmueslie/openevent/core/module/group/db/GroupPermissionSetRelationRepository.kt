package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupPermissionSetRelationRepository : GenericRepository<GroupPermissionSetRelation, Long> {
    fun existsByGroupIdAndPermissionSetId(groupId: Long, permissionSetId: Long): Boolean
    fun findByPermissionSetId(permissionSetId: Long): List<GroupPermissionSetRelation>
    fun findByGroupIdIn(groupIds: Collection<Long>): List<GroupPermissionSetRelation>

    fun save(relation: GroupPermissionSetRelation): GroupPermissionSetRelation
    fun deleteByGroupIdAndPermissionSetId(groupId: Long, permissionSetId: Long)
    fun deleteByGroupId(groupId: Long)
}
