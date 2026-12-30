package de.sambalmueslie.openevent.core.module.worship.song.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SongRepository : GenericRepository<SongData, Long> {
    fun findById(id: Long): SongData?
    fun findByIdIn(ids: Set<Long>): List<SongData>
    fun findBySiteIdIn(siteIds: Set<Long>): List<SongData>
    fun existsBySiteId(siteId: Long): Boolean
    fun save(data: SongData): SongData
    fun update(data: SongData): SongData
    fun deleteById(id: Long)
}
