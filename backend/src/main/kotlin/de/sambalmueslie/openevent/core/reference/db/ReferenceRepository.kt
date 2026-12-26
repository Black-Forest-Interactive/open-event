package de.sambalmueslie.openevent.core.reference.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface ReferenceRepository : DataObjectRepository<Long, ReferenceData> {
}
