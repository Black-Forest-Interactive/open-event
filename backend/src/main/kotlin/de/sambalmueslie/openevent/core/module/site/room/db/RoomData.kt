package de.sambalmueslie.openevent.core.module.site.room.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Room")
@Table(name = "room")
data class RoomData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var siteId: Long,

    @Column var name: String,
    @Column var label: String,
    @Column var floor: Int?,
    @Column var capacity: Int?,
    @Column @Enumerated(EnumType.STRING) var type: RoomType,
    @Column @Enumerated(EnumType.STRING) var status: RoomStatus,
    @Column var confirmationRequired: Boolean,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(site: Site, request: RoomChangeRequest, timestamp: LocalDateTime): RoomData {
            return RoomData(
                0,
                site.id,
                request.name,
                request.label,
                request.floor,
                request.capacity,
                request.type,
                request.status,
                request.confirmationRequired,
                timestamp
            )
        }
    }

    fun convert(): Room {
        return Room(id, siteId, name, label, floor, capacity, type, status, confirmationRequired)
    }

    fun update(request: RoomChangeRequest, timestamp: LocalDateTime): RoomData {
        name = request.name
        label = request.label
        floor = request.floor
        capacity = request.capacity
        type = request.type
        status = request.status
        confirmationRequired = request.confirmationRequired
        updated = timestamp
        return this
    }
}
