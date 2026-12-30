package de.sambalmueslie.openevent.core.module.worship.service.db

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface WorshipRepository : GenericRepository<WorshipData, Long> {
    fun findById(id: Long): WorshipData?
    fun findByIdIn(ids: Set<Long>): List<WorshipData>
    fun findBySiteIdInAndStartGreaterThanEquals(siteIds: Set<Long>, start: LocalDateTime): List<WorshipData>
    fun findByStatusAndSentIsNullAndStartBetween(status: WorshipStatus, from: LocalDateTime, to: LocalDateTime): List<WorshipData>
    fun existsBySiteId(siteId: Long): Boolean
    fun save(data: WorshipData): WorshipData
    fun update(data: WorshipData): WorshipData

    @Query("UPDATE worship_service SET changed = :changed WHERE id = :id")
    fun markChanged(id: Long, changed: LocalDateTime)

    @Query("UPDATE worship_service SET sent = :sent WHERE id = :id")
    fun markSent(id: Long, sent: LocalDateTime)

    @Query("UPDATE worship_service SET sent = :sent WHERE id = :id AND sent IS NULL")
    fun markFirstSent(id: Long, sent: LocalDateTime): Int
}
