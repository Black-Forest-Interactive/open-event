package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledReason
import java.time.LocalDateTime

data class AccountReviewDisabledInfo(
    val timestamp: LocalDateTime,
    val by: String?,
    val reason: AccountDisabledReason,
    val note: String,
)
