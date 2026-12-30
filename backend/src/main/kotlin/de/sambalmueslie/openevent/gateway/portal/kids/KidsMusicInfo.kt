package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicSettings

data class KidsMusicInfo(
    val site: KidsMusicSiteInfo,
    val team: KidsMusicTeamInfo?,
    val members: List<KidsMusicMemberInfo>,
    val recipients: Int,
    val days: List<KidsMusicDayInfo>,
    val usage: List<KidsMusicUsageInfo>,
    val settings: KidsMusicSettings?,
    val teams: List<KidsMusicTeamInfo>,
    val canManage: Boolean,
    val canSelectSongs: Boolean,
)
