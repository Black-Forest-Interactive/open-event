package de.sambalmueslie.openevent.core.module.worship.kids.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface KidsGroupRepository : GenericRepository<KidsGroupData, Long> {
    fun findByGroupId(groupId: Long): KidsGroupData?
    fun findAll(): List<KidsGroupData>
    fun save(data: KidsGroupData): KidsGroupData
    fun update(data: KidsGroupData): KidsGroupData
}
