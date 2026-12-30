package de.sambalmueslie.openevent.core.module.worship.song.program.api

import java.time.LocalTime

data class ProgramItemChangeRequest(
    val songId: Long? = null,
    val title: String = "",
    val key: String? = null,
    val start: LocalTime? = null,
    val minutes: Int? = null,
    val personId: Long? = null,
    val who: String = "",
    val note: String = "",
    val technique: String = "",
)
