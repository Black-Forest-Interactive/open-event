package de.sambalmueslie.openevent.core.platform.account.api

import java.time.LocalDateTime

data class AccountDisabledInfo(
    val timestamp: LocalDateTime,
    val actorId: Long?,
    val reason: AccountDisabledReason,
    val note: String,
)
