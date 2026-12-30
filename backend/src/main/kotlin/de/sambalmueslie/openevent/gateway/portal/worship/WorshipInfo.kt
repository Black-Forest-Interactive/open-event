package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import java.time.LocalDateTime

data class WorshipInfo(
    val id: Long,
    val siteId: Long,
    val title: String,
    val theme: String,
    val special: String,
    val offering: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val minutes: Int,
    val status: WorshipStatus,
    val sent: LocalDateTime?,
    val changedSinceSent: Boolean,
    val people: List<WorshipPersonInfo>,
    val teams: List<WorshipTeamInfo>,
    val items: List<WorshipItemInfo>,
    val canManage: Boolean,
    val canEditSongs: Boolean,
    val canSelectSongs: Boolean,
)
