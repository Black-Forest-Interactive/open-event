package de.sambalmueslie.openevent.core.module.eventvenue.db

import io.micronaut.data.annotation.Query
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface EventVenueRepository : CrudRepository<EventVenueData, Long> {
    fun findByLayoutId(layoutId: Long): List<EventVenueData>
    fun findByVenueIdIn(venueIds: Set<Long>): List<EventVenueData>
    fun findByBookingIdIn(bookingIds: Set<Long>): List<EventVenueData>

    @Query("SELECT event_id FROM event_venue WHERE event_id = :eventId FOR UPDATE")
    fun lock(eventId: Long): Long?
}
