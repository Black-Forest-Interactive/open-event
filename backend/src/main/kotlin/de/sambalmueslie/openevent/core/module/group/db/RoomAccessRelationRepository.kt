package de.sambalmueslie.openevent.core.module.group.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface RoomAccessRelationRepository : GenericRepository<RoomAccessRelation, Long> {
    fun existsByRoomIdAndGroupId(roomId: Long, groupId: Long): Boolean
    fun findByRoomId(roomId: Long): List<RoomAccessRelation>

    fun save(relation: RoomAccessRelation): RoomAccessRelation
    fun deleteByRoomIdAndGroupId(roomId: Long, groupId: Long)
}
