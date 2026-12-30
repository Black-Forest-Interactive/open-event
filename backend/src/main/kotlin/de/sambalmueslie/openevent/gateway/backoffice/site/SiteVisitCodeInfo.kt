package de.sambalmueslie.openevent.gateway.backoffice.site

import java.time.LocalDateTime

data class SiteVisitCodeInfo(
    val url: String,
    val created: LocalDateTime,
)
