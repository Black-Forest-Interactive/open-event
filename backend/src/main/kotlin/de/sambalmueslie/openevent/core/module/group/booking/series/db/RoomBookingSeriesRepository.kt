package de.sambalmueslie.openevent.core.module.group.booking.series.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface RoomBookingSeriesRepository : DataObjectRepository<Long, RoomBookingSeriesData>
