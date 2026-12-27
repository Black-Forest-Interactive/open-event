package de.sambalmueslie.openevent.core.base.responsibility.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface ResponsibilityRepository : DataObjectRepository<Long, ResponsibilityData> {
}