package de.sambalmueslie.openevent.core.module.site.visit.api

import java.time.LocalDateTime

data class SiteVisitCode(
    val siteId: Long,
    val token: String,
    val created: LocalDateTime,
)
