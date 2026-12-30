package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import java.time.LocalDateTime

data class WorshipEntryInfo(
    val id: Long,
    val siteId: Long,
    val title: String,
    val theme: String,
    val start: LocalDateTime,
    val status: WorshipStatus,
    val items: Int,
    val canManage: Boolean,
) {
    companion object {
        fun create(worship: Worship, items: Int, canManage: Boolean) =
            WorshipEntryInfo(worship.id, worship.siteId, worship.title, worship.theme, worship.start, worship.status, items, canManage)
    }
}
