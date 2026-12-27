package de.sambalmueslie.openevent.core.module.site.venue.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "Venue")
@Table(name = "venue")
data class VenueData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var roomId: Long,
    @Column var name: String,
    @Column var description: String,
    @Column @Enumerated(EnumType.STRING) var status: VenueStatus,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(room: Room, request: VenueChangeRequest, timestamp: LocalDateTime): VenueData {
            return VenueData(0, room.id, request.name, request.description, request.status, timestamp)
        }
    }

    fun convert(): Venue {
        return Venue(id, roomId, name, description, status)
    }

    fun update(request: VenueChangeRequest, timestamp: LocalDateTime): VenueData {
        name = request.name
        description = request.description
        status = request.status
        updated = timestamp
        return this
    }
}
