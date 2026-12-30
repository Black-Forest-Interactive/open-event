package de.sambalmueslie.openevent.core.module.worship.music.api

import java.time.LocalDate

data class KidsMusicUsage(
    val songId: Long,
    val count: Int,
    val lastSung: LocalDate,
)
