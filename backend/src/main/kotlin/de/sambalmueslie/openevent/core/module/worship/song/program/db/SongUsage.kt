package de.sambalmueslie.openevent.core.module.worship.song.program.db

import io.micronaut.core.annotation.Introspected
import java.time.LocalDateTime

@Introspected
data class SongUsage(
    val songId: Long,
    val lastStart: LocalDateTime,
)
