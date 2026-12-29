package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupRepository : DataObjectRepository<Long, GroupData> {
    fun findByStatus(status: GroupStatus, pageable: Pageable): Page<GroupData>
    fun findByStatusAndIdIn(status: GroupStatus, ids: Collection<Long>, pageable: Pageable): Page<GroupData>
    fun findByStatusAndIdNotIn(status: GroupStatus, ids: Collection<Long>, pageable: Pageable): Page<GroupData>
    fun findByAreaId(areaId: Long): List<GroupData>
    fun existsByAreaId(areaId: Long): Boolean
}