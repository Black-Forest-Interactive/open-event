package de.sambalmueslie.openevent.gateway.portal.notice

data class NoticeAccessInfo(
    val canManage: Boolean,
    val canContact: Boolean,
    val openRequests: Int,
    val sites: List<NoticeSiteInfo>,
)
