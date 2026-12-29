package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenue
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatSelection
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "EventVenue")
@Table(name = "event_venue")
data class EventVenueData(
    @Id var eventId: Long,
    @Column var venueId: Long,
    @Column var layoutId: Long?,
    @Column var bookingId: Long,
    @Column var bookingAdopted: Boolean,
    @Column @Enumerated(EnumType.STRING) var seatSelection: SeatSelection,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) {
    fun convert(): EventVenue {
        return EventVenue(eventId, venueId, layoutId, bookingId, bookingAdopted, seatSelection)
    }

    fun update(venueId: Long, layoutId: Long?, bookingId: Long, bookingAdopted: Boolean, timestamp: LocalDateTime, seatSelection: SeatSelection = this.seatSelection): EventVenueData {
        this.venueId = venueId
        this.layoutId = layoutId
        this.bookingId = bookingId
        this.bookingAdopted = bookingAdopted
        this.seatSelection = seatSelection
        updated = timestamp
        return this
    }
}
