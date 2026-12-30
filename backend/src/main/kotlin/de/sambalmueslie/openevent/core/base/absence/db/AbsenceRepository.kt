package de.sambalmueslie.openevent.core.base.absence.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDate

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AbsenceRepository : GenericRepository<AbsenceData, Long> {
    fun findByIdAndAccountId(id: Long, accountId: Long): AbsenceData?
    fun findByAccountIdAndFinishGreaterThanEqualsOrderByStart(accountId: Long, finish: LocalDate): List<AbsenceData>
    fun findByAccountIdInAndStartLessThanEqualsAndFinishGreaterThanEquals(accountIds: Set<Long>, start: LocalDate, finish: LocalDate): List<AbsenceData>
    fun save(data: AbsenceData): AbsenceData
    fun deleteById(id: Long)
}
