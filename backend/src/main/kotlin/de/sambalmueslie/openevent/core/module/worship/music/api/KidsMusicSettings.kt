package de.sambalmueslie.openevent.core.module.worship.music.api

import java.time.LocalTime

data class KidsMusicSettings(
    val groupId: Long?,
    val sendDays: Int?,
    val sendTime: LocalTime,
)
