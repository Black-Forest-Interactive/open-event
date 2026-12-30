package de.sambalmueslie.openevent.infrastructure.keycloak

import de.sambalmueslie.openevent.config.KeycloakConfig
import de.sambalmueslie.openevent.common.EmailValidator
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakGroup
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUser
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUserChangeRequest
import io.micronaut.http.client.exceptions.HttpClientException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class KeycloakService(
    private val client: KeycloakClient,
    private val config: KeycloakConfig,
) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(KeycloakService::class.java)
        private const val MAX_NAME_LENGTH = 255
        private const val UPDATE_PASSWORD = "UPDATE_PASSWORD"
        private const val DEFAULT_ROLES = "default-roles-"
        private val HIDDEN_ROLES = setOf("offline_access", "uma_authorization")
    }

    fun isEnabled() = config.isEnabled()

    fun getUser(id: String): KeycloakUser? = execute { token ->
        val user = client.getUser(token, config.realm, id) ?: return@execute null
        val own = client.getUserGroups(token, config.realm, id).associateBy { it.text("id") }
        val allowed = getAllowedGroups(token).associateBy { it.text("id") }
        val groups = (allowed + own).map { (groupId, group) -> group.toGroup(groupId in own, groupId in allowed) }.sortedBy { it.path }
        val roles = client.getRoles(token, config.realm, id).map { it.text("name") }.filter { it !in HIDDEN_ROLES && !it.startsWith(DEFAULT_ROLES) }.sorted()
        KeycloakUser(user.text("username"), user.text("firstName"), user.text("lastName"), user.text("email"), user["emailVerified"] == true, user["enabled"] == true, groups, roles)
    }

    fun updateUser(id: String, request: KeycloakUserChangeRequest): KeycloakUser? {
        val email = request.email.trim()
        val names = listOf(request.firstName.trim(), request.lastName.trim())
        if (!EmailValidator.isValid(email)) throw InvalidRequestException("Email is invalid")
        if (names.any { it.isBlank() || it.length > MAX_NAME_LENGTH }) throw InvalidRequestException("Name is invalid")
        val found = execute { token ->
            val user = client.getUser(token, config.realm, id) ?: return@execute false
            val emailChanged = !user.text("email").equals(email, true)
            val changes = mapOf("firstName" to names[0], "lastName" to names[1], "email" to email, "emailVerified" to (user["emailVerified"] == true && !emailChanged))
            client.updateUser(token, config.realm, id, user + changes)
            if (emailChanged) client.sendVerification(token, config.realm, id)
            true
        }
        return if (found) getUser(id) else null
    }

    fun setGroups(id: String, groupIds: Set<String>): KeycloakUser? {
        val user = getUser(id) ?: return null
        val editable = user.groups.filter { it.editable }
        if (!editable.map { it.id }.containsAll(groupIds)) throw InvalidRequestException("Group cannot be changed")
        execute { token ->
            editable.filter { it.id in groupIds && !it.member }.forEach { client.addGroup(token, config.realm, id, it.id) }
            editable.filter { it.id !in groupIds && it.member }.forEach { client.removeGroup(token, config.realm, id, it.id) }
        }
        return getUser(id)
    }

    fun setEnabled(id: String, value: Boolean): KeycloakUser? {
        val found = execute { token ->
            val user = client.getUser(token, config.realm, id) ?: return@execute false
            if (user["enabled"] != value) client.updateUser(token, config.realm, id, user + ("enabled" to value))
            if (!value) client.logout(token, config.realm, id)
            true
        }
        return if (found) getUser(id) else null
    }

    fun sendVerification(id: String) = execute { client.sendVerification(it, config.realm, id); true }

    fun sendPasswordReset(id: String) = execute { client.sendActions(it, config.realm, id, listOf(UPDATE_PASSWORD)); true }

    fun logout(id: String) = execute { client.logout(it, config.realm, id); true }

    private fun getAllowedGroups(token: String) = config.groups.map { it.trim().removePrefix("/") }.filter { it.isNotEmpty() }.mapNotNull { path ->
        client.getGroup(token, config.realm, path) ?: null.also { logger.warn("Cannot find group '$path' in Keycloak") }
    }

    private fun <T> execute(action: (String) -> T): T {
        if (!isEnabled()) throw InvalidRequestException("Keycloak is not configured")
        try {
            val request = mapOf("grant_type" to "client_credentials", "client_id" to config.clientId, "client_secret" to config.clientSecret)
            return action("Bearer ${client.getToken(config.realm, request).text("access_token")}")
        } catch (e: HttpClientException) {
            logger.error("Keycloak request failed: ${e.message}")
            throw InvalidRequestException("Keycloak request failed")
        }
    }

    private fun Map<String, Any?>.text(key: String) = this[key] as? String ?: ""

    private fun Map<String, Any?>.toGroup(member: Boolean, editable: Boolean): KeycloakGroup {
        val roles = (this["realmRoles"] as? List<*>).orEmpty().filterIsInstance<String>().sorted()
        return KeycloakGroup(text("id"), text("name"), text("path"), roles, member, editable)
    }
}
