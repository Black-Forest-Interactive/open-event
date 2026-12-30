package de.sambalmueslie.openevent.core.module.site.visit.db

import de.sambalmueslie.openevent.core.module.site.visit.api.SiteVisitCode
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.LocalDateTime

@Entity(name = "SiteVisitCode")
@Table(name = "site_visit_code")
data class SiteVisitCodeData(
    @Id val siteId: Long,
    @Column val token: String,
    @Column val created: LocalDateTime,
) {
    fun convert() = SiteVisitCode(siteId, token, created)
}
