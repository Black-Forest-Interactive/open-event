package de.sambalmueslie.openevent.core.module.worship.service.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface WorshipRecipientRepository : GenericRepository<WorshipRecipientData, Long> {
    fun findBySiteIdOrderByEmail(siteId: Long): List<WorshipRecipientData>
    fun save(data: WorshipRecipientData): WorshipRecipientData
    fun deleteBySiteId(siteId: Long)
}
