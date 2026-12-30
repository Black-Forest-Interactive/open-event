package de.sambalmueslie.openevent.core.module.worship.kids.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDate

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsDayRepository : GenericRepository<KidsDayData, Long> {
    fun findByIdAndGroupId(id: Long, groupId: Long): KidsDayData?
    fun findByGroupId(groupId: Long): List<KidsDayData>
    fun findByGroupIdAndDateGreaterThanEqualsOrderByDate(groupId: Long, date: LocalDate): List<KidsDayData>
    fun findByDateBetweenOrderByDate(from: LocalDate, until: LocalDate): List<KidsDayData>
    fun save(data: KidsDayData): KidsDayData
    fun update(data: KidsDayData): KidsDayData
    fun deleteById(id: Long)
}
