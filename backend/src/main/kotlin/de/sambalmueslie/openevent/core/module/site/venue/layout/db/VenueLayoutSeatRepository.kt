package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface VenueLayoutSeatRepository : DataObjectRepository<Long, VenueLayoutSeatData> {
    fun findByBlockIdIn(blockIds: Set<Long>): List<VenueLayoutSeatData>
    fun deleteByIdIn(ids: Set<Long>)
}
