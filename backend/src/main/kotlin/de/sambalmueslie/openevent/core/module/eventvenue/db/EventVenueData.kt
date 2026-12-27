package de.sambalmueslie.openevent.core.module.eventvenue.db

import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenue
import jakarta.persistence.Column
import jakarta.persistence.Entity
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

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) {
    fun convert(): EventVenue {
        return EventVenue(eventId, venueId, layoutId, bookingId, bookingAdopted)
    }

    fun update(venueId: Long, layoutId: Long?, bookingId: Long, bookingAdopted: Boolean, timestamp: LocalDateTime): EventVenueData {
        this.venueId = venueId
        this.layoutId = layoutId
        this.bookingId = bookingId
        this.bookingAdopted = bookingAdopted
        updated = timestamp
        return this
    }
}
