package de.sambalmueslie.openevent.core.module.group.invitation.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface GroupInvitationRepository : GenericRepository<GroupInvitationData, Long> {
    fun findByGroupId(groupId: Long): GroupInvitationData?
    fun findByToken(token: String): GroupInvitationData?

    fun save(data: GroupInvitationData): GroupInvitationData
    fun update(data: GroupInvitationData): GroupInvitationData
    fun deleteByGroupId(groupId: Long)
}
