package de.sambalmueslie.openevent.core.platform.account.api

data class AccountSetupRequest(
    val account: AccountChangeRequest,
    val profile: ProfileChangeRequest
)
