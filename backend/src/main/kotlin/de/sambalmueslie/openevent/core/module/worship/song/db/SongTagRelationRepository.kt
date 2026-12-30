package de.sambalmueslie.openevent.core.module.worship.song.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SongTagRelationRepository : GenericRepository<SongTagRelation, Long> {
    fun findBySongIdIn(songIds: Set<Long>): List<SongTagRelation>
    fun save(relation: SongTagRelation): SongTagRelation
    fun deleteBySongId(songId: Long)
}
