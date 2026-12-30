package de.sambalmueslie.openevent.gateway

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.EventTestData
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

private const val USER_HEADER = "X-Test-User"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.module-filter", value = "true")
class ModuleFilterTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.module-filter")
    class TestAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            if (request.headers[USER_HEADER] == null) return Mono.empty()
            return Mono.just(getAuthentication("user@test.de", "event.read", "group.read", "group.admin", "event.admin", "address.read", "address.write", "settings.admin"))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var moduleService: ModuleService

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var eventService: EventCrudService

    private val eventPaths = listOf("/api/portal/finder", "/api/portal/registration/1/details", "/api/portal/image/event/1/banner")
    private val groupPaths = listOf("/api/portal/group", "/api/portal/group/own", "/api/portal/group/area", "/api/portal/group/property", "/api/portal/group/responsibility")

    @AfterEach
    fun enableModules() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
    }

    private fun <T : Any> execute(request: MutableHttpRequest<T>, user: Boolean = true): HttpStatus {
        if (user) request.header(USER_HEADER, "user")
        return try {
            client.toBlocking().exchange<T, String>(request, String::class.java).status
        } catch (e: HttpClientResponseException) {
            e.status
        }
    }

    private fun get(path: String, user: Boolean = true) = execute(HttpRequest.GET<Any>(path), user)

    private fun setEnabled(key: String, enabled: Boolean) = execute(HttpRequest.PUT("/api/backoffice/module/$key/enabled", PatchRequest(enabled)))

    @Test
    fun groupEndpointsAreLockedWhileTheModuleIsDisabled() {
        groupPaths.forEach { assertEquals(HttpStatus.OK, get(it), it) }

        assertEquals(HttpStatus.OK, setEnabled("group", false))
        groupPaths.forEach { assertEquals(HttpStatus.NOT_FOUND, get(it), it) }
        assertEquals(HttpStatus.NOT_FOUND, get("/api/external/appointment/unknown", false))
        assertEquals(HttpStatus.OK, get("/api/portal/finder"))
        assertEquals(HttpStatus.OK, get("/api/backoffice/group"))

        assertEquals(HttpStatus.OK, setEnabled("group", true))
        groupPaths.forEach { assertEquals(HttpStatus.OK, get(it), it) }
    }

    @Test
    fun eventEndpointsAreLockedWhileTheModuleIsDisabled() {
        val owner = accountStorage.create(AccountTestData.accountRequest(name = "owner", externalId = "external-id"))
        val event = EventTestData.create(eventService, owner, EventTestData.createRequest(location = null))
        val eventPath = "/api/portal/event/${event.id}"
        assertEquals(HttpStatus.OK, get(eventPath))
        assertEquals(HttpStatus.OK, get("/api/portal/finder"))
        assertEquals(HttpStatus.OK, get("/api/external/event/settings", false))
        assertEquals(HttpStatus.OK, execute(HttpRequest.POST("/api/portal/address/import", "")))

        assertEquals(HttpStatus.OK, setEnabled("event", false))
        (eventPaths + eventPath).forEach { assertEquals(HttpStatus.NOT_FOUND, get(it), it) }
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.POST("/api/portal/address/import", "")))
        assertEquals(HttpStatus.OK, get("/api/portal/address"))
        assertEquals(HttpStatus.NOT_FOUND, get("/api/external/event/settings", false))
        assertEquals(HttpStatus.NOT_FOUND, get("/api/external/event/share-id", false))
        assertEquals(HttpStatus.OK, get("/api/external/settings/title", false))
        assertEquals(HttpStatus.OK, get("/api/portal/group"))
        assertEquals(HttpStatus.OK, get("/api/backoffice/event/${event.id}"))

        assertEquals(HttpStatus.OK, setEnabled("event", true))
        assertEquals(HttpStatus.OK, get(eventPath))
        assertEquals(HttpStatus.OK, get("/api/portal/finder"))
        assertEquals(HttpStatus.OK, get("/api/external/event/settings", false))
    }

    @Test
    fun worshipEndpointsAreLockedWhileTheModuleIsDisabled() {
        val paths = listOf("/api/portal/kids", "/api/portal/song", "/api/portal/service")
        paths.forEach { assertEquals(HttpStatus.OK, get(it), it) }

        assertEquals(HttpStatus.OK, setEnabled("worship", false))
        paths.forEach { assertEquals(HttpStatus.NOT_FOUND, get(it), it) }
        assertEquals(HttpStatus.NOT_FOUND, get("/api/external/kids/unknown", false))
        assertEquals(HttpStatus.OK, get("/api/portal/group"))

        assertEquals(HttpStatus.OK, setEnabled("worship", true))
        assertEquals(HttpStatus.OK, setEnabled("group", false))
        assertEquals(listOf(HttpStatus.NOT_FOUND, HttpStatus.OK, HttpStatus.OK), paths.map { get(it) })
        assertEquals(HttpStatus.OK, setEnabled("group", true))
        assertEquals(HttpStatus.OK, setEnabled("site", false))
        assertEquals(listOf(HttpStatus.OK, HttpStatus.NOT_FOUND, HttpStatus.NOT_FOUND), paths.map { get(it) })
    }

    @Test
    fun lockedEndpointsStillRequireALogin() {
        moduleService.setEnabled("group", false)

        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/portal/group", false))
        assertEquals(HttpStatus.UNAUTHORIZED, get("/api/backoffice/module", false))
    }

    @Test
    fun unknownModuleIsNotFound() {
        assertEquals(HttpStatus.NOT_FOUND, setEnabled("unknown", false))
        assertEquals(HttpStatus.OK, get("/api/backoffice/module"))
    }
}
