package de.sambalmueslie.openevent.core.module.notice.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDateTime

data class Notice(
    override val id: Long,
    val accountId: Long,
    val siteId: Long,
    val kind: NoticeKind,
    val category: NoticeCategory,
    val title: String,
    val description: String,
    val priceType: NoticePriceType?,
    val price: Int?,
    val place: String,
    val phone: String,
    val status: NoticeStatus,
    val reason: String,
    val created: LocalDateTime,
    val published: LocalDateTime?,
    val expires: LocalDateTime?,
) : BusinessObject<Long>
