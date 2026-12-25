package de.sambalmueslie.openevent.core.group.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupRepository : DataObjectRepository<Long, GroupData> {
    fun existsByAreaId(areaId: Long): Boolean
}