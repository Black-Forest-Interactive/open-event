package de.sambalmueslie.openevent.core.module.worship.song.program.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface ProgramItemRepository : GenericRepository<ProgramItemData, Long> {
    fun findByServiceIdOrderByPosition(serviceId: Long): List<ProgramItemData>
    fun findByServiceIdIn(serviceIds: Set<Long>): List<ProgramItemData>
    fun findByIdAndServiceId(id: Long, serviceId: Long): ProgramItemData?
    fun existsBySongId(songId: Long): Boolean
    fun save(data: ProgramItemData): ProgramItemData
    fun update(data: ProgramItemData): ProgramItemData
    fun deleteById(id: Long)

    @Query("UPDATE program_item SET position = :position WHERE id = :id")
    fun updatePosition(id: Long, position: Int)

    @Query("SELECT p.song_id AS song_id, MAX(a.start) AS last_start FROM program_item p INNER JOIN worship_service a ON a.id = p.service_id WHERE p.song_id IN (:songIds) AND a.status = 'ACTIVE' AND a.start <= :until GROUP BY p.song_id")
    fun findUsage(songIds: Set<Long>, until: LocalDateTime): List<SongUsage>

    @Query("SELECT p.song_id AS song_id, COUNT(DISTINCT a.id) AS amount FROM program_item p INNER JOIN worship_service a ON a.id = p.service_id WHERE p.song_id IN (:songIds) AND a.status = 'ACTIVE' AND a.start >= :from AND a.start <= :until GROUP BY p.song_id")
    fun countUsage(songIds: Set<Long>, from: LocalDateTime, until: LocalDateTime): List<SongCount>
}
