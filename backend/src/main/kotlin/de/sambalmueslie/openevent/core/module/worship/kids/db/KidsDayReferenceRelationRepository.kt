package de.sambalmueslie.openevent.core.module.worship.kids.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsDayReferenceRelationRepository : GenericRepository<KidsDayReferenceRelation, Long> {
    fun findByDayIdInOrderByPosition(dayIds: Set<Long>): List<KidsDayReferenceRelation>
    fun save(relation: KidsDayReferenceRelation): KidsDayReferenceRelation

    @Query("UPDATE kids_day_reference SET position = :position WHERE day_id = :dayId AND reference_id = :referenceId")
    fun updatePosition(dayId: Long, referenceId: Long, position: Int)
}
