package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupSiteRelationRepository : GenericRepository<GroupSiteRelation, Long> {
    fun findByGroupId(groupId: Long): GroupSiteRelation?
    fun findBySiteId(siteId: Long): List<GroupSiteRelation>
    fun findAll(): List<GroupSiteRelation>

    fun save(relation: GroupSiteRelation): GroupSiteRelation
    fun update(relation: GroupSiteRelation): GroupSiteRelation
    fun deleteByGroupId(groupId: Long)
}
