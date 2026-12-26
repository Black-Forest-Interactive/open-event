package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.account.api.AccountInfo
import java.time.LocalDateTime

data class GroupAnnouncementInfo(
    val id: Long,
    val subject: String,
    val content: String,
    val author: AccountInfo,
    val timestamp: LocalDateTime,
)
