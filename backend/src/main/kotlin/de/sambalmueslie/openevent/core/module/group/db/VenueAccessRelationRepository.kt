package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface VenueAccessRelationRepository : GenericRepository<VenueAccessRelation, Long> {
    fun existsByVenueIdAndGroupId(venueId: Long, groupId: Long): Boolean
    fun findByVenueId(venueId: Long): List<VenueAccessRelation>

    fun save(relation: VenueAccessRelation): VenueAccessRelation
    fun deleteByVenueIdAndGroupId(venueId: Long, groupId: Long)
    fun deleteByVenueId(venueId: Long)
}
