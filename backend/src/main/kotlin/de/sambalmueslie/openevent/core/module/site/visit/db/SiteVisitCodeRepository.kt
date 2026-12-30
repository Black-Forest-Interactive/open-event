package de.sambalmueslie.openevent.core.module.site.visit.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SiteVisitCodeRepository : GenericRepository<SiteVisitCodeData, Long> {
    fun findBySiteId(siteId: Long): SiteVisitCodeData?
    fun findByToken(token: String): SiteVisitCodeData?

    fun save(data: SiteVisitCodeData): SiteVisitCodeData
    fun update(data: SiteVisitCodeData): SiteVisitCodeData
    fun deleteBySiteId(siteId: Long)
}
