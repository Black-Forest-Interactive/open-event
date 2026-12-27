package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "VenueLayout")
@Table(name = "venue_layout")
data class VenueLayoutData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var venueId: Long,
    @Column var name: String,
    @Column var defaultLayout: Boolean,
    @Column var floorUrl: String,
    @Column var floorOpacity: Int?,
    @Column var floorScale: Int?,
    @Column var floorX: Int?,
    @Column var floorY: Int?,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(venue: Venue, request: VenueLayoutChangeRequest, timestamp: LocalDateTime): VenueLayoutData {
            return VenueLayoutData(
                0,
                venue.id,
                request.name,
                false,
                request.floorUrl,
                request.floorOpacity,
                request.floorScale,
                request.floorX,
                request.floorY,
                timestamp
            )
        }
    }

    fun convert(): VenueLayout {
        return VenueLayout(id, venueId, name, defaultLayout, floorUrl, floorOpacity, floorScale, floorX, floorY)
    }

    fun update(request: VenueLayoutChangeRequest, timestamp: LocalDateTime): VenueLayoutData {
        name = request.name
        floorUrl = request.floorUrl
        floorOpacity = request.floorOpacity
        floorScale = request.floorScale
        floorX = request.floorX
        floorY = request.floorY
        updated = timestamp
        return this
    }
}
