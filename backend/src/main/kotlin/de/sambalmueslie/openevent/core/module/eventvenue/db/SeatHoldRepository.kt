package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface SeatHoldRepository : DataObjectRepository<Long, SeatHoldData> {
    fun findByTokenAndEventId(token: String, eventId: Long): SeatHoldData?
    fun findByEventIdAndExpiresGreaterThan(eventId: Long, timestamp: LocalDateTime): List<SeatHoldData>
    fun deleteByEventId(eventId: Long)
    fun deleteByEventIdAndExpiresLessThanEquals(eventId: Long, timestamp: LocalDateTime)
}
