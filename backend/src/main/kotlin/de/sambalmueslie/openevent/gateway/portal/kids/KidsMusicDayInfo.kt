package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.gateway.portal.worship.WorshipSongInfo
import java.time.LocalDate

data class KidsMusicDayInfo(
    val date: LocalDate,
    val songs: List<WorshipSongInfo>,
    val text: String,
)
