package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupScheduleRelationRepository : GenericRepository<GroupScheduleRelation, Long> {
    fun existsByGroupIdAndScheduleId(groupId: Long, scheduleId: Long): Boolean
    fun findByScheduleId(scheduleId: Long): List<GroupScheduleRelation>
    fun findByGroupId(groupId: Long): List<GroupScheduleRelation>

    fun save(relation: GroupScheduleRelation): GroupScheduleRelation
    fun deleteByGroupIdAndScheduleId(groupId: Long, scheduleId: Long)
    fun deleteByGroupId(groupId: Long)
}
