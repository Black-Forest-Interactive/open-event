package de.sambalmueslie.openevent.core.module.worship.song.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "SongTag")
@Table(name = "song_tag")
data class SongTagRelation(
    @Column val songId: Long,
    @Column val name: String,
)
