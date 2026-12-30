package de.sambalmueslie.openevent.gateway.external.appointment

import java.time.LocalDateTime

data class PublicProgram(
    val title: String,
    val theme: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val minutes: Int,
    val items: List<PublicProgramItem>,
)
