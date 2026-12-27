package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupChannelRelationRepository : GenericRepository<GroupChannelRelation, Long> {
    fun existsByGroupIdAndChannelId(groupId: Long, channelId: Long): Boolean
    fun existsByGroupId(groupId: Long): Boolean
    fun findByGroupId(groupId: Long): List<GroupChannelRelation>

    fun save(relation: GroupChannelRelation): GroupChannelRelation
    fun deleteByGroupIdAndChannelId(groupId: Long, channelId: Long)
    fun deleteByGroupId(groupId: Long)
}
