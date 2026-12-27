package de.sambalmueslie.openevent.core.module.event.location.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface LocationRepository : DataObjectRepository<Long, LocationData> {
    fun findByEventId(eventId: Long): LocationData?
    fun findByEventIdIn(eventIds: Set<Long>): List<LocationData>
}
