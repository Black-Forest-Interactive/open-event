package de.sambalmueslie.openevent.core.platform.account.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class AccountChangeRequest(
    val name: String,
    val iconUrl: String,
    val externalId: String?,
) : BusinessObjectChangeRequest
