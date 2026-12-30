package de.sambalmueslie.openevent.infrastructure.keycloak

import de.sambalmueslie.openevent.config.KeycloakConfig
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.keycloak.api.KeycloakUserChangeRequest
import io.micronaut.http.HttpResponse
import io.micronaut.http.client.exceptions.HttpClientException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class KeycloakServiceTest {

    private val client = mockk<KeycloakClient>()
    private val config = KeycloakConfig().apply {
        url = "http://keycloak"
        realm = "church"
        clientId = "open-event"
        clientSecret = "test"
        groups = listOf("/office", " team/hosts ", "missing")
    }
    private val service = KeycloakService(client, config)
    private val token = "Bearer abc"
    private val user = mapOf("id" to "u1", "username" to "paula", "firstName" to "Paula", "lastName" to "P", "email" to "paula@test.de", "emailVerified" to true, "enabled" to true, "attributes" to mapOf("phone" to listOf("1")))
    private val updated = slot<Map<String, Any?>>()

    init {
        every { client.getToken("church", any()) } returns mapOf("access_token" to "abc")
        every { client.getUser(token, "church", "u1") } returns user
        every { client.getUser(token, "church", "none") } returns null
        every { client.getUserGroups(token, "church", "u1") } returns listOf(group("g2", "team/hosts", "event.write"), group("g9", "admins", "realm-admin"))
        every { client.getGroup(token, "church", "office") } returns group("g1", "office", "account.admin")
        every { client.getGroup(token, "church", "team/hosts") } returns group("g2", "team/hosts", "event.write")
        every { client.getGroup(token, "church", "missing") } returns null
        every { client.getRoles(token, "church", "u1") } returns listOf("event.write", "default-roles-church", "offline_access").map { mapOf("name" to it) }
        every { client.updateUser(token, "church", "u1", capture(updated)) } returns HttpResponse.noContent()
        every { client.sendVerification(token, "church", "u1") } returns HttpResponse.noContent()
        every { client.logout(token, "church", "u1") } returns HttpResponse.noContent()
        every { client.addGroup(token, "church", "u1", any()) } returns HttpResponse.noContent()
        every { client.removeGroup(token, "church", "u1", any()) } returns HttpResponse.noContent()
    }

    private fun group(id: String, path: String, role: String) = mapOf("id" to id, "name" to path.substringAfterLast("/"), "path" to "/$path", "realmRoles" to listOf(role))

    @Test
    fun userContainsGroupsAndRoles() {
        val result = service.getUser("u1")!!
        assertEquals(listOf("g9 true false", "g1 false true", "g2 true true"), result.groups.map { "${it.id} ${it.member} ${it.editable}" })
        assertEquals(listOf("event.write"), result.roles)
        assertNull(service.getUser("none"))
    }

    @Test
    fun onlyAllowedGroupsCanBeChanged() {
        service.setGroups("u1", setOf("g1"))
        verify(exactly = 1) { client.addGroup(token, "church", "u1", "g1") }
        verify(exactly = 1) { client.removeGroup(token, "church", "u1", "g2") }
        verify(exactly = 0) { client.removeGroup(token, "church", "u1", "g9") }
        assertThrows<InvalidRequestException> { service.setGroups("u1", setOf("g9")) }
        assertThrows<InvalidRequestException> { service.setGroups("u1", setOf("other")) }
    }

    @Test
    fun changedEmailNeedsToBeVerifiedAgain() {
        service.updateUser("u1", KeycloakUserChangeRequest(" Pia ", "P", "paula@test.de"))
        assertEquals(listOf("Pia", true, user["attributes"]), listOf(updated.captured["firstName"], updated.captured["emailVerified"], updated.captured["attributes"]))
        verify(exactly = 0) { client.sendVerification(any(), any(), any()) }
        service.updateUser("u1", KeycloakUserChangeRequest("Pia", "P", "pia@test.de"))
        assertEquals(false, updated.captured["emailVerified"])
        verify(exactly = 1) { client.sendVerification(token, "church", "u1") }
        assertThrows<InvalidRequestException> { service.updateUser("u1", KeycloakUserChangeRequest("Pia", " ", "pia@test.de")) }
        assertThrows<InvalidRequestException> { service.updateUser("u1", KeycloakUserChangeRequest("Pia", "P", "pia")) }
        assertNull(service.updateUser("none", KeycloakUserChangeRequest("Pia", "P", "pia@test.de")))
    }

    @Test
    fun disablingEndsAllSessions() {
        service.setEnabled("u1", false)
        assertEquals(false, updated.captured["enabled"])
        verify(exactly = 1) { client.logout(token, "church", "u1") }
    }

    @Test
    fun failuresAreReported() {
        every { client.getToken(any(), any()) } throws HttpClientException("down")
        assertThrows<InvalidRequestException> { service.getUser("u1") }
        config.clientSecret = ""
        assertFalse(service.isEnabled())
        assertThrows<InvalidRequestException> { service.getUser("u1") }
    }
}
