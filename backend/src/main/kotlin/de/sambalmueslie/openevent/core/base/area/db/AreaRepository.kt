package de.sambalmueslie.openevent.core.base.area.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AreaRepository : DataObjectRepository<Long, AreaData> {
}