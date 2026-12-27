package de.sambalmueslie.openevent.core.module.group.booking.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface RoomBookingRepository : DataObjectRepository<Long, RoomBookingData> {
    fun findByRoomIdAndStartLessThanAndFinishGreaterThanOrderByStart(roomId: Long, finish: LocalDateTime, start: LocalDateTime): List<RoomBookingData>
    fun existsByRoomIdAndStatusAndStartLessThanAndFinishGreaterThan(roomId: Long, status: RoomBookingStatus, finish: LocalDateTime, start: LocalDateTime): Boolean
    fun findByAccountIdAndFinishGreaterThanOrderByStart(accountId: Long, finish: LocalDateTime): List<RoomBookingData>
    fun findByRoomIdInAndStatusAndFinishGreaterThanOrderByStart(roomIds: Set<Long>, status: RoomBookingStatus, finish: LocalDateTime): List<RoomBookingData>
    fun findByStatusAndCreatedLessThanEquals(status: RoomBookingStatus, created: LocalDateTime): List<RoomBookingData>
    fun findByStatusAndSeriesIdIsNullAndStartLessThanEquals(status: RoomBookingStatus, start: LocalDateTime): List<RoomBookingData>
    fun findBySeriesIdOrderByStart(seriesId: Long): List<RoomBookingData>

    @Query("SELECT id FROM room WHERE id = :roomId FOR UPDATE")
    fun lockRoom(roomId: Long): Long?
}
