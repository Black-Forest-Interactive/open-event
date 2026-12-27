package de.sambalmueslie.openevent.core.module.group.booking.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import java.time.LocalDateTime

interface RoomBookingStorage : Storage<Long, RoomBooking, RoomBookingChangeRequest> {
    fun resetCache()
    fun create(request: RoomBookingChangeRequest, room: Room, group: Group, account: Account, status: RoomBookingStatus, series: RoomBookingSeries? = null): RoomBooking
    fun get(room: Room, from: LocalDateTime, to: LocalDateTime): List<RoomBooking>
    fun getUpcoming(account: Account, from: LocalDateTime): List<RoomBooking>
    fun getRequested(rooms: List<Room>, from: LocalDateTime): List<RoomBooking>
    fun getOverdue(created: LocalDateTime, start: LocalDateTime): List<RoomBooking>
    fun get(series: RoomBookingSeries): List<RoomBooking>
    fun lock(roomId: Long)
    fun isOccupied(roomId: Long, start: LocalDateTime, finish: LocalDateTime): Boolean
    fun updateStatus(id: Long, allowed: Set<RoomBookingStatus>, status: RoomBookingStatus, reason: String = ""): RoomBooking
}
