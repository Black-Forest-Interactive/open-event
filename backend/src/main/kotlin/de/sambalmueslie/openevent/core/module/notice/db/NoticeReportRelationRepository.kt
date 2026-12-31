package de.sambalmueslie.openevent.core.module.notice.db

import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository

@JdbcRepository(dialect = Dialect.POSTGRES)
interface NoticeReportRelationRepository : GenericRepository<NoticeReportRelation, Long> {
    fun findAll(): List<NoticeReportRelation>
    fun existsByNoticeIdAndAccountId(noticeId: Long, accountId: Long): Boolean
    fun save(relation: NoticeReportRelation): NoticeReportRelation
    fun deleteByNoticeId(noticeId: Long)
}
