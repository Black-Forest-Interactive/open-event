package de.sambalmueslie.openevent.core.module.site.visit.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SiteVisitRepository : GenericRepository<SiteVisitData, Long> {
    fun findBySiteIdAndAccountId(siteId: Long, accountId: Long): SiteVisitData?
    fun findByAccountIdOrderByVisitedDesc(accountId: Long): List<SiteVisitData>

    fun save(data: SiteVisitData): SiteVisitData
    fun update(data: SiteVisitData): SiteVisitData
}
