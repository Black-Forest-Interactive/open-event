package de.sambalmueslie.openevent.config

import io.micronaut.context.annotation.ConfigurationProperties

@ConfigurationProperties("keycloak")
class KeycloakConfig {
    var url: String = ""
    var realm: String = ""
    var clientId: String = ""
    var clientSecret: String = ""
    var groups: List<String> = emptyList()

    fun isEnabled() = listOf(url, realm, clientId, clientSecret).all { it.isNotBlank() }
}
