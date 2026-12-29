package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.common.DataObject
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "EventPlace")
@Table(name = "event_place")
data class EventPlaceData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,

    @Column var eventId: Long,
    @Column var blockId: Long,
    @Column var seatId: Long?,
    @Column var ticketId: Long? = null,
    @Column var holdId: Long? = null,
    @Column var reservationId: Long? = null,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) : DataObject {

    fun assign(ticketId: Long, timestamp: LocalDateTime): EventPlaceData {
        this.ticketId = ticketId
        holdId = null
        reservationId = null
        updated = timestamp
        return this
    }

    fun hold(holdId: Long?, timestamp: LocalDateTime): EventPlaceData {
        this.holdId = holdId
        updated = timestamp
        return this
    }
}
