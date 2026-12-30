package de.sambalmueslie.openevent.core.module.site.visit.api

import java.time.LocalDateTime

data class SiteVisit(
    val siteId: Long,
    val accountId: Long,
    val visited: LocalDateTime,
)
