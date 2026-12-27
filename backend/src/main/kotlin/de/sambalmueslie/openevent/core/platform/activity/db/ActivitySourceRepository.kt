package de.sambalmueslie.openevent.core.platform.activity.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface ActivitySourceRepository : DataObjectRepository<Long, ActivitySourceData> {
    fun findByKey(key: String): ActivitySourceData?
}