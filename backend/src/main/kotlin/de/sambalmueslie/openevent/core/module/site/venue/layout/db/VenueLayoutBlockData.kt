package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlock
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockType
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeat
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "VenueLayoutBlock")
@Table(name = "venue_layout_block")
data class VenueLayoutBlockData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var layoutId: Long,
    @Column @Enumerated(EnumType.STRING) var type: VenueLayoutBlockType,
    @Column var name: String,
    @Column var capacity: Int?,
    @Column var accessible: Boolean,
    @Column var posX: Int?,
    @Column var posY: Int?,
    @Column var width: Int?,
    @Column var height: Int?,
    @Column var rotation: Int,
    @Column var sortOrder: Int,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(layoutId: Long, sortOrder: Int, request: VenueLayoutBlockChangeRequest, timestamp: LocalDateTime): VenueLayoutBlockData {
            return VenueLayoutBlockData(
                0,
                layoutId,
                request.type,
                request.name,
                request.capacity,
                request.accessible,
                request.posX,
                request.posY,
                request.width,
                request.height,
                request.rotation,
                sortOrder,
                timestamp
            )
        }
    }

    fun convert(seats: List<VenueLayoutSeat>): VenueLayoutBlock {
        return VenueLayoutBlock(id, type, name, capacity, accessible, posX, posY, rotation, seats, width, height)
    }

    fun update(sortOrder: Int, request: VenueLayoutBlockChangeRequest, timestamp: LocalDateTime): VenueLayoutBlockData {
        this.sortOrder = sortOrder
        type = request.type
        name = request.name
        capacity = request.capacity
        accessible = request.accessible
        posX = request.posX
        posY = request.posY
        width = request.width
        height = request.height
        rotation = request.rotation
        updated = timestamp
        return this
    }
}
