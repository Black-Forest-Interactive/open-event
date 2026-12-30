package de.sambalmueslie.openevent.core.module.worship.music.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDate

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsMusicRepository : GenericRepository<KidsMusicData, Long> {
    fun findBySiteId(siteId: Long): KidsMusicData?
    fun findByGroupIdIn(groupIds: Set<Long>): List<KidsMusicData>
    fun findBySendDaysIsNotNull(): List<KidsMusicData>
    fun save(data: KidsMusicData): KidsMusicData
    fun update(data: KidsMusicData): KidsMusicData

    @Query("UPDATE kids_music SET processed = :date WHERE site_id = :siteId AND (processed IS NULL OR processed < :date)")
    fun markProcessed(siteId: Long, date: LocalDate): Int
}
