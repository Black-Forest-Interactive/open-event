package de.sambalmueslie.openevent.core.module.event.ticket.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.CrudRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface TicketSettingsRepository : CrudRepository<TicketSettingsData, Long>
