package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface EventPlaceRepository : DataObjectRepository<Long, EventPlaceData> {
    fun findByEventId(eventId: Long): List<EventPlaceData>
    fun findByHoldIdOrderById(holdId: Long): List<EventPlaceData>
    fun existsByEventIdAndHoldIdIsNull(eventId: Long): Boolean
    fun findByReservationIdOrderById(reservationId: Long): List<EventPlaceData>
    fun findByEventIdInListAndReservationIdIsNotNull(eventIds: Set<Long>): List<EventPlaceData>
    fun deleteByIdIn(ids: Set<Long>)
    fun deleteByHoldId(holdId: Long)
    fun deleteByTicketIdIn(ticketIds: Set<Long>)

    @Query("SELECT COUNT(*) FROM event_place p INNER JOIN venue_layout_block b ON b.id = p.block_id WHERE b.layout_id IN (:layoutIds) AND p.hold_id IS NULL")
    fun countBookedByLayoutIds(layoutIds: Set<Long>): Long
}
