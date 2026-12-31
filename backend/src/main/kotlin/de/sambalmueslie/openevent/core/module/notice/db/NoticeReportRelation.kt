package de.sambalmueslie.openevent.core.module.notice.db

import de.sambalmueslie.openevent.core.module.notice.api.NoticeReport
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.LocalDateTime

@Suppress("JpaMissingIdInspection")
@Entity(name = "NoticeReport")
@Table(name = "notice_report")
data class NoticeReportRelation(
    @Column val noticeId: Long,
    @Column val accountId: Long,
    @Column val reason: String,
    @Column val created: LocalDateTime,
) {
    fun convert() = NoticeReport(noticeId, accountId, reason, created)
}
