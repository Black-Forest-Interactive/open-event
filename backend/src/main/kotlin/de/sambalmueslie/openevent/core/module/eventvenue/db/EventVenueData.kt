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
    @Column var setupMinutes: Int,
    @Column var teardownMinutes: Int,

    @Column var created: LocalDateTime,
    @Column var updated: LocalDateTime? = null
) {
    fun convert(): EventVenue {
        return EventVenue(eventId, venueId, layoutId, bookingId, bookingAdopted, seatSelection, setupMinutes, teardownMinutes)
    }

    fun update(value: EventVenue, timestamp: LocalDateTime): EventVenueData {
        venueId = value.venueId
        layoutId = value.layoutId
        bookingId = value.bookingId
        bookingAdopted = value.bookingAdopted
        seatSelection = value.seatSelection
        setupMinutes = value.setupMinutes
        teardownMinutes = value.teardownMinutes
        updated = timestamp
        return this
    }
}
