package de.sambalmueslie.openevent.core.module.notice.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class NoticeChangeRequest(
    val siteId: Long,
    val kind: NoticeKind,
    val category: NoticeCategory,
    val title: String,
    val description: String,
    val priceType: NoticePriceType? = null,
    val price: Int? = null,
    val place: String = "",
    val phone: String = "",
) : BusinessObjectChangeRequest
