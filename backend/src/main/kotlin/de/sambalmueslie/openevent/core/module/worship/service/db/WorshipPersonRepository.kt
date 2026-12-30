package de.sambalmueslie.openevent.core.module.worship.service.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface WorshipPersonRepository : GenericRepository<WorshipPersonData, Long> {
    fun findByServiceIdOrderByPosition(serviceId: Long): List<WorshipPersonData>
    fun findByAccountId(accountId: Long): List<WorshipPersonData>
    fun save(data: WorshipPersonData): WorshipPersonData
    fun update(data: WorshipPersonData): WorshipPersonData
    fun deleteByIdIn(ids: Set<Long>)
}
