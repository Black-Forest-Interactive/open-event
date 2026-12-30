package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import java.time.LocalDateTime

data class AccountReviewInfo(
    val account: AccountInfo,
    val status: AccountStatus,
    val registered: LocalDateTime,
    val lastLogin: LocalDateTime?,
    val withoutLogin: Boolean,
    val groups: List<String>,
    val knownBy: List<String>,
    val visits: List<AccountReviewVisitInfo>,
    val confirmed: LocalDateTime?,
    val confirmedBy: String?,
    val disabled: AccountReviewDisabledInfo?,
)
