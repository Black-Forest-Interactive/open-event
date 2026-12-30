package de.sambalmueslie.openevent.core.module.worship.music.db

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.LocalDate

@Suppress("JpaMissingIdInspection")
@Entity(name = "KidsSong")
@Table(name = "kids_song")
data class KidsSongRelation(
    @Column val siteId: Long,
    @Column val date: LocalDate,
    @Column val songId: Long,
    @Column val position: Int,
)
