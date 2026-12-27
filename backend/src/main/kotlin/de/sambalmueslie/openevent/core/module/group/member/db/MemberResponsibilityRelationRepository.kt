package de.sambalmueslie.openevent.core.module.group.member.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface MemberResponsibilityRelationRepository : GenericRepository<MemberResponsibilityRelation, Long> {
    fun findByMemberIdIn(memberIds: Set<Long>): List<MemberResponsibilityRelation>

    fun saveAll(relations: List<MemberResponsibilityRelation>): List<MemberResponsibilityRelation>
    fun deleteByMemberIdAndResponsibilityId(memberId: Long, responsibilityId: Long)
}
