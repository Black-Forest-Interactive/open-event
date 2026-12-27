package de.sambalmueslie.openevent.core.platform.account.api

data class AccountValidationResult(
    val created: Boolean,
    val account: Account,
    val profile: Profile,
    val info: AccountInfo
)
