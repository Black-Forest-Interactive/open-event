package de.sambalmueslie.openevent.gateway.portal.notice

import java.time.LocalDateTime

data class NoticeReportInfo(
    val name: String,
    val reason: String,
    val created: LocalDateTime,
)
