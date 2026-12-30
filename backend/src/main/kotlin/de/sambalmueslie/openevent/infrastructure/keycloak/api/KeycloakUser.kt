package de.sambalmueslie.openevent.infrastructure.keycloak.api

data class KeycloakUser(
    val username: String,
    val firstName: String,
    val lastName: String,
    val email: String,
    val emailVerified: Boolean,
    val enabled: Boolean,
    val groups: List<KeycloakGroup>,
    val roles: List<String>,
)
