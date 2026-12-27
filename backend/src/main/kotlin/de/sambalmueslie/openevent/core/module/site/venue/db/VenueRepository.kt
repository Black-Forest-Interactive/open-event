package de.sambalmueslie.openevent.core.module.site.venue.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface VenueRepository : DataObjectRepository<Long, VenueData> {
    fun findByRoomId(roomId: Long): VenueData?
    fun findByRoomIdIn(roomIds: Set<Long>): List<VenueData>
}
