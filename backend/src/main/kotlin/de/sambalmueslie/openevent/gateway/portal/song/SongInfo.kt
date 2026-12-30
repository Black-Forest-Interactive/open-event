package de.sambalmueslie.openevent.gateway.portal.song

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import java.time.LocalDate

data class SongInfo(
    val id: Long,
    val siteId: Long,
    val title: String,
    val author: String,
    val key: String?,
    val meter: String?,
    val tempo: Int?,
    val duration: Int?,
    val tags: List<String>,
    val references: List<Reference>,
    val lastSung: LocalDate?,
    val canManage: Boolean,
) {
    companion object {
        fun create(song: Song, references: List<Reference>, lastSung: LocalDate?, canManage: Boolean) =
            SongInfo(song.id, song.siteId, song.title, song.author, song.key, song.meter, song.tempo, song.duration, song.tags, references, lastSung, canManage)
    }
}
