package de.sambalmueslie.openevent.core.module.worship.song.program.api

import java.time.LocalTime

data class ProgramItem(
    val id: Long,
    val serviceId: Long,
    val songId: Long?,
    val title: String,
    val key: String?,
    val start: LocalTime?,
    val minutes: Int?,
    val personId: Long?,
    val who: String,
    val note: String,
    val technique: String,
)
