package de.sambalmueslie.openevent.core.base.audience.db


import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface AudienceRepository : DataObjectRepository<Long, AudienceData> {
    fun findByName(name: String): AudienceData?
}
