package de.sambalmueslie.openevent.core.module.worship.service.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface WorshipSettingsRepository : GenericRepository<WorshipSettingsData, Long> {
    fun findBySiteId(siteId: Long): WorshipSettingsData?
    fun save(data: WorshipSettingsData): WorshipSettingsData
    fun update(data: WorshipSettingsData): WorshipSettingsData
}
