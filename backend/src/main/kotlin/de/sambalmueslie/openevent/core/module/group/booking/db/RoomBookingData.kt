package de.sambalmueslie.openevent.core.module.group.booking.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "RoomBooking")
@Table(name = "room_booking")
data class RoomBookingData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var roomId: Long,
    @Column var groupId: Long,
    @Column var accountId: Long,
    @Column var seriesId: Long?,

    @Column var title: String,
    @Column var start: LocalDateTime,
    @Column var finish: LocalDateTime,
    @Column @Enumerated(EnumType.STRING) var status: RoomBookingStatus,
    @Column var reason: String,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(
            room: Room, group: Group, account: Account, series: RoomBookingSeries?, status: RoomBookingStatus, request: RoomBookingChangeRequest, timestamp: LocalDateTime
        ): RoomBookingData {
            return RoomBookingData(0, room.id, group.id, account.id, series?.id, request.title, request.start, request.finish, status, "", timestamp)
        }
    }

    fun convert(): RoomBooking {
        return RoomBooking(id, roomId, groupId, accountId, seriesId, title, start, finish, status, reason, created)
    }

    fun update(request: RoomBookingChangeRequest, timestamp: LocalDateTime): RoomBookingData {
        title = request.title
        start = request.start
        finish = request.finish
        updated = timestamp
        return this
    }

    fun update(status: RoomBookingStatus, reason: String, timestamp: LocalDateTime): RoomBookingData {
        this.status = status
        this.reason = reason
        updated = timestamp
        return this
    }
}
