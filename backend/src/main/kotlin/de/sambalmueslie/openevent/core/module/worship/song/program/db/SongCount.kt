package de.sambalmueslie.openevent.core.module.worship.song.program.db

import io.micronaut.core.annotation.Introspected

@Introspected
data class SongCount(
    val songId: Long,
    val amount: Long,
)
