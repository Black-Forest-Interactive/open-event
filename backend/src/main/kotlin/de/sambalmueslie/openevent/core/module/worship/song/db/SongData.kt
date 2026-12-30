package de.sambalmueslie.openevent.core.module.worship.song.db

import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "Song")
@Table(name = "song")
data class SongData(
    @Id @GeneratedValue var id: Long,
    @Column val siteId: Long,
    @Column val title: String,
    @Column val author: String,
    @Column val songKey: String?,
    @Column val meter: String?,
    @Column val tempo: Int?,
    @Column val duration: Int?,
    @Column val created: LocalDateTime,
    @Column val updated: LocalDateTime? = null,
) {
    fun convert(tags: List<String>) = Song(id, siteId, title, author, songKey, meter, tempo, duration, tags)
}
