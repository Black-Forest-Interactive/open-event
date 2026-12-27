package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.DataObject
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeat
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeatChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeatType
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "VenueLayoutSeat")
@Table(name = "venue_layout_seat")
data class VenueLayoutSeatData(
    @Id @GeneratedValue var id: Long = 0,

    @Column var blockId: Long,
    @Column var rowLabel: String,
    @Column var seatNumber: Int,
    @Column @Enumerated(EnumType.STRING) var type: VenueLayoutSeatType,
    @Column var posX: Int?,
    @Column var posY: Int?,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    companion object {
        fun create(blockId: Long, request: VenueLayoutSeatChangeRequest, timestamp: LocalDateTime): VenueLayoutSeatData {
            return VenueLayoutSeatData(0, blockId, request.rowLabel, request.seatNumber, request.type, request.posX, request.posY, timestamp)
        }
    }

    fun convert(): VenueLayoutSeat {
        return VenueLayoutSeat(id, rowLabel, seatNumber, type, posX, posY)
    }

    fun matches(blockId: Long, request: VenueLayoutSeatChangeRequest): Boolean {
        return this.blockId == blockId && convert() == VenueLayoutSeat(id, request.rowLabel, request.seatNumber, request.type, request.posX, request.posY)
    }

    fun update(blockId: Long, request: VenueLayoutSeatChangeRequest, timestamp: LocalDateTime): VenueLayoutSeatData {
        this.blockId = blockId
        rowLabel = request.rowLabel
        seatNumber = request.seatNumber
        type = request.type
        posX = request.posX
        posY = request.posY
        updated = timestamp
        return this
    }
}
