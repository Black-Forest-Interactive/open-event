package de.sambalmueslie.openevent.core.module.eventvenue.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface EventVenueRepository : CrudRepository<EventVenueData, Long> {
    fun findByVenueIdIn(venueIds: Set<Long>): List<EventVenueData>
    fun findByBookingIdIn(bookingIds: Set<Long>): List<EventVenueData>
}
