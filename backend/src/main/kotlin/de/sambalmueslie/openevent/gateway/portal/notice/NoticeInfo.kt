package de.sambalmueslie.openevent.gateway.portal.notice

import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.module.notice.api.NoticeCategory
import de.sambalmueslie.openevent.core.module.notice.api.NoticeKind
import de.sambalmueslie.openevent.core.module.notice.api.NoticePriceType
import de.sambalmueslie.openevent.core.module.notice.api.NoticeStatus
import java.time.LocalDateTime

data class NoticeInfo(
    val id: Long,
    val siteId: Long,
    val siteName: String,
    val kind: NoticeKind,
    val category: NoticeCategory,
    val title: String,
    val description: String,
    val priceType: NoticePriceType?,
    val price: Int?,
    val place: String,
    val phone: String,
    val author: NoticeAuthorInfo?,
    val own: Boolean,
    val status: NoticeStatus,
    val reason: String,
    val created: LocalDateTime,
    val published: LocalDateTime?,
    val expires: LocalDateTime?,
    val reports: List<NoticeReportInfo>,
) {
    companion object {
        fun create(notice: Notice, siteName: String, own: Boolean, author: NoticeAuthorInfo?, showContact: Boolean, reports: List<NoticeReportInfo>) = NoticeInfo(
            notice.id, notice.siteId, siteName, notice.kind, notice.category, notice.title, notice.description, notice.priceType, notice.price, notice.place,
            if (showContact) notice.phone else "", author.takeIf { showContact }, own, notice.status, notice.reason, notice.created, notice.published, notice.expires, reports
        )
    }
}
