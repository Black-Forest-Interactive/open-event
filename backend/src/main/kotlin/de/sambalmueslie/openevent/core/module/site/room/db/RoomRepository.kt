package de.sambalmueslie.openevent.core.module.site.room.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface RoomRepository : DataObjectRepository<Long, RoomData> {
    fun findBySiteId(siteId: Long): List<RoomData>
}
