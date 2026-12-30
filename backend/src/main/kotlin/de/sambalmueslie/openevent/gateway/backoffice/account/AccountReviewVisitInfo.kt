package de.sambalmueslie.openevent.gateway.backoffice.account

import java.time.LocalDateTime

data class AccountReviewVisitInfo(
    val site: String,
    val visited: LocalDateTime,
)
