package de.sambalmueslie.openevent.core.module.notice.api

import java.time.LocalDateTime

data class NoticeReport(
    val noticeId: Long,
    val accountId: Long,
    val reason: String,
    val created: LocalDateTime,
)
