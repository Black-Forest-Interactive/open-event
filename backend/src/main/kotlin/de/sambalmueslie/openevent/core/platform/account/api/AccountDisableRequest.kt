package de.sambalmueslie.openevent.core.platform.account.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class AccountDisableRequest(
    val reason: AccountDisabledReason,
    val note: String = "",
) : BusinessObjectChangeRequest
