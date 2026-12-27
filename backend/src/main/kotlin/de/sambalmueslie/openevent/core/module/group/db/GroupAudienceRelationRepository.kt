package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupAudienceRelationRepository : GenericRepository<GroupAudienceRelation, Long> {
    fun findByGroupId(groupId: Long): List<GroupAudienceRelation>

    fun saveAll(relations: List<GroupAudienceRelation>): List<GroupAudienceRelation>
    fun deleteByAudienceIdAndGroupId(audienceId: Long, groupId: Long)
    fun deleteByGroupId(groupId: Long)
}
