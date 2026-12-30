package de.sambalmueslie.openevent.core.module.worship.service.db

import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "WorshipService")
@Table(name = "worship_service")
data class WorshipData(
    @Id @GeneratedValue var id: Long,
    @Column val siteId: Long,
    @Column val title: String,
    @Column val theme: String,
    @Column val special: String,
    @Column val offering: String,
    @Column val start: LocalDateTime,
    @Column @Enumerated(EnumType.STRING) val status: WorshipStatus,
    @Column val changed: LocalDateTime,
    @Column val sent: LocalDateTime?,
    @Column val created: LocalDateTime,
) {
    fun convert() = Worship(id, siteId, title, theme, special, offering, start, status, changed, sent, created)
}
