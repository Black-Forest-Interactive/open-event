package de.sambalmueslie.openevent.core.module.group.member.db

import de.sambalmueslie.openevent.common.DataObjectRepository
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect

@JdbcRepository(dialect = Dialect.POSTGRES)
interface MemberRepository : DataObjectRepository<Long, MemberData> {

    fun findByGroupId(groupId: Long): List<MemberData>
    fun findByAccountId(accountId: Long): List<MemberData>
    fun existsByGroupIdAndAccountId(groupId: Long, accountId: Long): Boolean
    fun findByGroupIdAndAccountId(groupId: Long, accountId: Long): MemberData?
}