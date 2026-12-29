package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SeatReservationRepository : DataObjectRepository<Long, SeatReservationData> {
    fun findByEventIdOrderById(eventId: Long): List<SeatReservationData>
    fun findByIdAndEventId(id: Long, eventId: Long): SeatReservationData?
}
