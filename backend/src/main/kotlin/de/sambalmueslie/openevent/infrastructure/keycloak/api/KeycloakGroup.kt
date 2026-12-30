package de.sambalmueslie.openevent.infrastructure.keycloak.api

data class KeycloakGroup(
    val id: String,
    val name: String,
    val path: String,
    val roles: List<String>,
    val member: Boolean,
    val editable: Boolean,
)
