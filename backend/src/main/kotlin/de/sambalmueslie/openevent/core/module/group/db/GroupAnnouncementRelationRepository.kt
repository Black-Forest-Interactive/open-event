package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupAnnouncementRelationRepository : GenericRepository<GroupAnnouncementRelation, Long> {
    fun existsByGroupIdAndAnnouncementId(groupId: Long, announcementId: Long): Boolean
    fun findByGroupId(groupId: Long): List<GroupAnnouncementRelation>
    fun findByGroupIdOrderByAnnouncementIdDesc(groupId: Long, pageable: Pageable): Page<GroupAnnouncementRelation>

    fun save(relation: GroupAnnouncementRelation): GroupAnnouncementRelation
    fun deleteByGroupIdAndAnnouncementId(groupId: Long, announcementId: Long)
    fun deleteByGroupId(groupId: Long)
}
