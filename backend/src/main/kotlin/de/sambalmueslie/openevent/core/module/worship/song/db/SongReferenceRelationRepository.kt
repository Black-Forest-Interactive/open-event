package de.sambalmueslie.openevent.core.module.worship.song.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SongReferenceRelationRepository : GenericRepository<SongReferenceRelation, Long> {
    fun findBySongIdInOrderByPosition(songIds: Set<Long>): List<SongReferenceRelation>
    fun save(relation: SongReferenceRelation): SongReferenceRelation

    @Query("UPDATE song_reference SET position = :position WHERE song_id = :songId AND reference_id = :referenceId")
    fun updatePosition(songId: Long, referenceId: Long, position: Int)
}
