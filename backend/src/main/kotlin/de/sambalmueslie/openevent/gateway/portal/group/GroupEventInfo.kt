package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.account.api.AccountInfo
import de.sambalmueslie.openevent.core.event.api.Event
import java.time.LocalDateTime

data class GroupEventInfo(
    val id: Long,
    val title: String,
    val shortText: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val owner: AccountInfo,
) {
    companion object {
        fun create(event: Event) = GroupEventInfo(event.id, event.title, event.shortText, event.start, event.finish, event.owner.copy(email = ""))
    }
}
