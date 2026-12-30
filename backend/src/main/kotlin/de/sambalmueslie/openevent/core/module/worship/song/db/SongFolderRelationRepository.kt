package de.sambalmueslie.openevent.core.module.worship.song.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SongFolderRelationRepository : GenericRepository<SongFolderRelation, Long> {
    fun findBySiteIdOrderByPosition(siteId: Long): List<SongFolderRelation>
    fun save(relation: SongFolderRelation): SongFolderRelation

    @Query("UPDATE song_folder SET position = :position WHERE site_id = :siteId AND reference_id = :referenceId")
    fun updatePosition(siteId: Long, referenceId: Long, position: Int)
}
