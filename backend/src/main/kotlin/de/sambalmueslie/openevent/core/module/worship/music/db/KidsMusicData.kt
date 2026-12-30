package de.sambalmueslie.openevent.core.module.worship.music.db

import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicSettings
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDate
import java.time.LocalTime

@Entity(name = "KidsMusic")
@Table(name = "kids_music")
data class KidsMusicData(
    @Id val siteId: Long,
    @Column val groupId: Long?,
    @Column val sendDays: Int?,
    @Column val sendTime: LocalTime,
    @Column val processed: LocalDate?,
) {
    fun convert() = KidsMusicSettings(groupId, sendDays, sendTime)
}
