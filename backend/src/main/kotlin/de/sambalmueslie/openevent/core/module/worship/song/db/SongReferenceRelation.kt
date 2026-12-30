package de.sambalmueslie.openevent.core.module.worship.song.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "SongReference")
@Table(name = "song_reference")
data class SongReferenceRelation(
    @Column val songId: Long,
    @Column val referenceId: Long,
    @Column val position: Int,
)
