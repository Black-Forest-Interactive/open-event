package de.sambalmueslie.openevent.core.module.site.visit.db

import de.sambalmueslie.openevent.core.module.site.visit.api.SiteVisit
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity(name = "SiteVisit")
@Table(name = "site_visit")
data class SiteVisitData(
    @Id @GeneratedValue(strategy = GenerationType.SEQUENCE) var id: Long = 0,
    @Column val siteId: Long,
    @Column val accountId: Long,
    @Column val visited: LocalDateTime,
) {
    fun convert() = SiteVisit(siteId, accountId, visited)
}
