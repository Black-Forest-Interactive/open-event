package de.sambalmueslie.openevent.core.module.notice.db

import de.sambalmueslie.openevent.core.module.notice.api.NoticeStatus
import io.micronaut.data.jdbc.annotation.JdbcRepository
import io.micronaut.data.model.query.builder.sql.Dialect
import io.micronaut.data.repository.GenericRepository
import java.time.LocalDateTime

@JdbcRepository(dialect = Dialect.POSTGRES)
interface NoticeRepository : GenericRepository<NoticeData, Long> {
    fun findById(id: Long): NoticeData?
    fun findByIdIn(ids: Set<Long>): List<NoticeData>
    fun findByAccountIdOrderByIdDesc(accountId: Long): List<NoticeData>
    fun findByStatusOrderById(status: NoticeStatus): List<NoticeData>
    fun findByStatusAndExpiresAfterOrderByPublishedDesc(status: NoticeStatus, expires: LocalDateTime): List<NoticeData>
    fun findByStatusAndExpiresLessThanEquals(status: NoticeStatus, expires: LocalDateTime): List<NoticeData>
    fun save(data: NoticeData): NoticeData
    fun update(data: NoticeData): NoticeData
    fun deleteById(id: Long)
}
