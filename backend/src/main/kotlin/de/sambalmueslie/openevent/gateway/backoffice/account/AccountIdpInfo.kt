package de.sambalmueslie.openevent.gateway.backoffice.account

import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUser

data class AccountIdpInfo(
    val available: Boolean,
    val own: Boolean = false,
    val user: KeycloakUser? = null,
)
