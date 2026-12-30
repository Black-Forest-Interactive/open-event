package de.sambalmueslie.openevent.infrastructure.keycloak.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class KeycloakUserChangeRequest(
    val firstName: String,
    val lastName: String,
    val email: String,
) : BusinessObjectChangeRequest
