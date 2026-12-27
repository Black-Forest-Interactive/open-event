package de.sambalmueslie.openevent.core.module.site.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SitePermissionSetRelationRepository : GenericRepository<SitePermissionSetRelation, Long> {
    fun existsBySiteIdAndPermissionSetId(siteId: Long, permissionSetId: Long): Boolean
    fun findBySiteId(siteId: Long): List<SitePermissionSetRelation>

    fun save(relation: SitePermissionSetRelation): SitePermissionSetRelation
    fun deleteBySiteIdAndPermissionSetId(siteId: Long, permissionSetId: Long)
    fun deleteBySiteId(siteId: Long)
}
