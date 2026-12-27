package de.sambalmueslie.openevent.core.module.group.booking.series.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.persistence.*
import java.time.LocalDate
import java.time.LocalDateTime

@Entity(name = "RoomBookingSeries")
@Table(name = "room_booking_series")
data class RoomBookingSeriesData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var roomId: Long,
    @Column var groupId: Long,
    @Column var accountId: Long,
    @Column var scheduleId: Long,

    @Column var title: String,
    @Column var validUntil: LocalDate,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(room: Room, group: Group, account: Account, schedule: Schedule, request: RoomBookingSeriesChangeRequest, timestamp: LocalDateTime): RoomBookingSeriesData {
            return RoomBookingSeriesData(0, room.id, group.id, account.id, schedule.id, request.title, request.validUntil, timestamp)
        }
    }

    fun convert(): RoomBookingSeries {
        return RoomBookingSeries(id, roomId, groupId, accountId, scheduleId, title, validUntil, created)
    }

    fun update(request: RoomBookingSeriesChangeRequest, timestamp: LocalDateTime): RoomBookingSeriesData {
        title = request.title
        validUntil = request.validUntil
        updated = timestamp
        return this
    }
}
