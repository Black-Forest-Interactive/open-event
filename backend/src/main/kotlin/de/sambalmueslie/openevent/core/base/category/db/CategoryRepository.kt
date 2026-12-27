package de.sambalmueslie.openevent.core.base.category.db


import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface CategoryRepository : DataObjectRepository<Long, CategoryData> {
    fun findByName(name: String): CategoryData?
}
