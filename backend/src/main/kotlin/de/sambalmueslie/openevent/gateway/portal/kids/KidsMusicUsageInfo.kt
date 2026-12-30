package de.sambalmueslie.openevent.gateway.portal.kids

import java.time.LocalDate

data class KidsMusicUsageInfo(
    val songId: Long,
    val title: String,
    val count: Int,
    val lastSung: LocalDate,
)
