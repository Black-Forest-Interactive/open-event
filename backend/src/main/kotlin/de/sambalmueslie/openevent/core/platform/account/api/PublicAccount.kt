package de.sambalmueslie.openevent.core.platform.account.api

import io.micronaut.serde.annotation.Serdeable

@Serdeable
data class PublicAccount (
    val name: String,
)

fun AccountInfo.toPublicAccount(): PublicAccount {
    return PublicAccount(getTitle())
}
