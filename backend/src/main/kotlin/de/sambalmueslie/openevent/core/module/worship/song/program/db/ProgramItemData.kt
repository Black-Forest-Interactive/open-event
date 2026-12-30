package de.sambalmueslie.openevent.core.module.worship.song.program.db

import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItem
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalTime

@Entity(name = "ProgramItem")
@Table(name = "program_item")
data class ProgramItemData(
    @Id @GeneratedValue var id: Long,
    @Column val serviceId: Long,
    @Column val position: Int,
    @Column val songId: Long?,
    @Column val title: String,
    @Column val songKey: String?,
    @Column val start: LocalTime?,
    @Column val minutes: Int?,
    @Column val personId: Long?,
    @Column val who: String,
    @Column val note: String,
    @Column val technique: String,
) {
    fun convert() = ProgramItem(id, serviceId, songId, title, songKey, start, minutes, personId, who, note, technique)
}
