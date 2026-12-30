package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.module.worship.song.api.Song

data class WorshipSongInfo(
    val id: Long,
    val title: String,
    val author: String,
    val key: String?,
    val meter: String?,
    val tempo: Int?,
    val references: List<Reference>,
) {
    companion object {
        fun create(song: Song, references: List<Reference>) = WorshipSongInfo(song.id, song.title, song.author, song.key, song.meter, song.tempo, references)
    }
}
