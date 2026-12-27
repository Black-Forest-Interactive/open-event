package de.sambalmueslie.openevent.core.platform.menu.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import de.sambalmueslie.openevent.core.platform.menu.api.MenuApp
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface MenuGroupRepository : DataObjectRepository<Long, MenuGroupData> {
    fun findByAppOrderByPosition(app: MenuApp): List<MenuGroupData>
    fun deleteByApp(app: MenuApp)
}
