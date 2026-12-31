package de.sambalmueslie.openevent.gateway

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.integration.getAuthentication
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.MutableHttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.security.authentication.Authentication
import io.micronaut.security.filters.AuthenticationFetcher
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

private const val USER_HEADER = "X-Test-Roles"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.menu-controller", value = "true")
class MenuControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.menu-controller")
    class MenuAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val roles = request.headers[USER_HEADER] ?: return Mono.empty()
            return Mono.just(getAuthentication("user@test.de", *roles.split(",").toTypedArray()))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @AfterEach
    fun reset() {
        execute(HttpRequest.DELETE<Any>("/api/backoffice/menu/PORTAL/layout"))
    }

    private fun <T : Any> execute(request: MutableHttpRequest<T>, roles: String? = "settings.admin,group.read"): Pair<HttpStatus, String> {
        if (roles != null) request.header(USER_HEADER, roles)
        return try {
            client.toBlocking().exchange<T, String>(request, String::class.java).let { Pair(it.status, it.body() ?: "") }
        } catch (e: HttpClientResponseException) {
            Pair(e.status, "")
        }
    }

    @Test
    fun menuDependsOnTheRoles() {
        val (status, portal) = execute(HttpRequest.GET<Any>("/api/portal/menu"))
        assertEquals(HttpStatus.OK, status)
        assertEquals(
            """{"groups":[{"title":"nav.group.community","items":[{"key":"group","url":"/group","text":"group.title","icon":"diversity_3","active":true},{"key":"team","url":"/team","text":"team.title","icon":"groups","active":true}]},""" +
                """{"title":"nav.group.info","items":[{"key":"imprint","url":"/imprint","text":"imprint.title","icon":"policy","active":true}]}],"tabs":[],"modules":["event","group","notice","site","worship"]}""", portal
        )
        val (_, backoffice) = execute(HttpRequest.GET<Any>("/api/backoffice/menu"))
        assertTrue(backoffice.contains("/settings") && backoffice.contains("/module") && !backoffice.contains("/cache"))
        assertEquals(HttpStatus.UNAUTHORIZED, execute(HttpRequest.GET<Any>("/api/portal/menu"), null).first)
    }

    @Test
    fun layoutCanBeReadChangedAndReset() {
        val path = "/api/backoffice/menu/PORTAL/layout"
        val (status, layout) = execute(HttpRequest.GET<Any>(path))
        assertEquals(HttpStatus.OK, status)

        val (changed, result) = execute(HttpRequest.PUT(path, layout.replace("nav.group.info", "Infos")))
        assertEquals(HttpStatus.OK, changed)
        assertEquals(layout.replace("nav.group.info", "Infos"), result)
        assertTrue(execute(HttpRequest.GET<Any>("/api/portal/menu")).second.contains("Infos"))

        val (reset, default) = execute(HttpRequest.DELETE<Any>(path))
        assertEquals(HttpStatus.OK, reset)
        assertTrue(default.contains("nav.group.info"))
    }

    @Test
    fun layoutRequiresTheAdminPermission() {
        val path = "/api/backoffice/menu/PORTAL/layout"
        val roles = "settings.read,event.admin"
        val expected = execute(HttpRequest.GET<Any>("/api/backoffice/module"), roles).first
        assertNotEquals(HttpStatus.OK, expected)
        assertEquals(expected, execute(HttpRequest.GET<Any>(path), roles).first)
        assertEquals(expected, execute(HttpRequest.PUT(path, """{"groups":[]}"""), roles).first)
        assertEquals(expected, execute(HttpRequest.DELETE<Any>(path), roles).first)
    }
}
