package de.sambalmueslie.openevent.core.base.permission.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface PermissionSetAccountRelationRepository : GenericRepository<PermissionSetAccountRelation, Long> {
    fun existsByPermissionSetIdAndAccountId(permissionSetId: Long, accountId: Long): Boolean
    fun findByPermissionSetId(permissionSetId: Long): List<PermissionSetAccountRelation>
    fun findByAccountId(accountId: Long): List<PermissionSetAccountRelation>

    fun save(relation: PermissionSetAccountRelation): PermissionSetAccountRelation
    fun deleteByPermissionSetIdAndAccountId(permissionSetId: Long, accountId: Long)
    fun deleteByPermissionSetId(permissionSetId: Long)
}
