package de.sambalmueslie.openevent.core.module.worship.music.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDate

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsSongRelationRepository : GenericRepository<KidsSongRelation, Long> {
    fun findBySiteIdAndDateGreaterThanEqualsOrderByPosition(siteId: Long, date: LocalDate): List<KidsSongRelation>
    fun findBySiteIdAndDateLessThanEquals(siteId: Long, date: LocalDate): List<KidsSongRelation>
    fun existsBySongId(songId: Long): Boolean
    fun save(relation: KidsSongRelation): KidsSongRelation
    fun deleteBySiteIdAndDate(siteId: Long, date: LocalDate)
}
