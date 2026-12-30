package de.sambalmueslie.openevent.core.module.worship.song.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table

@Suppress("JpaMissingIdInspection")
@Entity(name = "SongFolder")
@Table(name = "song_folder")
data class SongFolderRelation(
    @Column val siteId: Long,
    @Column val referenceId: Long,
    @Column val position: Int,
)
