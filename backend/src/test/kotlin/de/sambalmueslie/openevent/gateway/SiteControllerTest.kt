package de.sambalmueslie.openevent.gateway

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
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
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

private const val USER_HEADER = "X-Test-Roles"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.site-controller", value = "true")
class SiteControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.site-controller")
    class SiteAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val roles = request.headers[USER_HEADER] ?: return Mono.empty()
            return Mono.just(getAuthentication("user@test.de", *roles.split(",").toTypedArray()))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var accountStorage: AccountStorage

    private val path = "/api/backoffice/site"
    private val invalidSite =
        """{"name":" ","description":"","status":"ACTIVE","imageUrl":"","address":{"street":"a","streetNumber":"1","zip":"1","city":"b","country":"c","additionalInfo":"","lat":0,"lon":0}}"""
    private val layout = """{"name":"Reihen","floorUrl":"","blocks":[]}"""
    private val venue = """{"name":"Saal","description":"","status":"ACTIVE"}"""
    private val room = """{"name":"Saal","label":"","type":"OTHER","status":"ACTIVE","confirmationRequired":true}"""
    private val permissionSet = """{"name":"Leitung","description":"","roles":["group.read"]}"""

    private fun <T : Any> execute(request: MutableHttpRequest<T>, roles: String?): Pair<HttpStatus, String> {
        if (roles != null) request.header(USER_HEADER, roles)
        return try {
            client.toBlocking().exchange<T, String>(request, String::class.java).let { Pair(it.status, it.body() ?: "") }
        } catch (e: HttpClientResponseException) {
            Pair(e.status, e.response.getBody(String::class.java).orElse(""))
        }
    }

    private fun requestsForUnknownSite(): List<MutableHttpRequest<*>> {
        val permission = "$path/-1/permission"
        return listOf(
            HttpRequest.GET<Any>("$path/-1"),
            HttpRequest.GET<Any>("$path/-1/address"),
            HttpRequest.DELETE<Any>("$path/-1"),
            HttpRequest.GET<Any>("$path/-1/room"),
            HttpRequest.POST("$path/-1/room", room),
            HttpRequest.PUT("$path/-1/room/1", room),
            HttpRequest.DELETE<Any>("$path/-1/room/1"),
            HttpRequest.GET<Any>("$path/-1/room/1/group"),
            HttpRequest.PUT("$path/-1/room/1/group/1", ""),
            HttpRequest.DELETE<Any>("$path/-1/room/1/group/1"),
            HttpRequest.GET<Any>("$path/-1/venue"),
            HttpRequest.PUT("$path/-1/room/1/venue", venue),
            HttpRequest.DELETE<Any>("$path/-1/room/1/venue"),
            HttpRequest.GET<Any>("$path/-1/room/1/venue/group"),
            HttpRequest.PUT("$path/-1/room/1/venue/group/1", ""),
            HttpRequest.DELETE<Any>("$path/-1/room/1/venue/group/1"),
            HttpRequest.DELETE<Any>("$path/-1/room/1/venue/group"),
            HttpRequest.GET<Any>("$path/-1/room/1/venue/layout"),
            HttpRequest.GET<Any>("$path/-1/room/1/venue/layout/1"),
            HttpRequest.POST("$path/-1/room/1/venue/layout", layout),
            HttpRequest.PUT("$path/-1/room/1/venue/layout/1", layout),
            HttpRequest.PUT("$path/-1/room/1/venue/layout/1/default", ""),
            HttpRequest.POST("$path/-1/room/1/venue/layout/1/copy", """{"name":"Kopie"}"""),
            HttpRequest.DELETE<Any>("$path/-1/room/1/venue/layout/1"),
            HttpRequest.GET<Any>(permission),
            HttpRequest.POST(permission, permissionSet),
            HttpRequest.PUT("$permission/1", permissionSet),
            HttpRequest.DELETE<Any>("$permission/1"),
            HttpRequest.GET<Any>("$permission/1/account"),
            HttpRequest.PUT("$permission/1/account/1", ""),
            HttpRequest.DELETE<Any>("$permission/1/account/1"),
            HttpRequest.GET<Any>("$permission/1/group"),
            HttpRequest.PUT("$permission/1/group/1", ""),
            HttpRequest.DELETE<Any>("$permission/1/group/1"),
        )
    }

    @Test
    fun rolesAndSitesCanBeRead() {
        assertEquals(Pair(HttpStatus.OK, """["group.read","group.manage","room.book","room.manage","venue.manage","ticket.scan","song.read","song.manage","service.read","service.manage","notice.manage"]"""), execute(HttpRequest.GET<Any>("$path/role"), "site.admin"))
        assertEquals(HttpStatus.OK, execute(HttpRequest.GET<Any>(path), "site.admin").first)
    }

    @Test
    fun unknownSitesAndInvalidRequestsAreRejected() {
        val existing = accountStorage.findByExternalId("external-id")
        val account = existing ?: accountStorage.create(AccountTestData.accountRequest(externalId = "external-id"))
        try {
            requestsForUnknownSite().forEach { assertEquals(HttpStatus.NOT_FOUND, execute(it, "site.admin").first, "${it.method} ${it.path}") }
            val (status, body) = execute(HttpRequest.POST(path, invalidSite), "site.admin")
            assertEquals(HttpStatus.BAD_REQUEST, status)
            assertTrue(body.contains("Name cannot be blank"), body)
        } finally {
            if (existing == null) accountStorage.delete(account.id)
        }
    }

    @Test
    fun siteAdminIsRequired() {
        requestsForUnknownSite().forEach { assertEquals(HttpStatus.UNAUTHORIZED, execute(it, "group.admin,settings.admin").first, "${it.method} ${it.path}") }
        requestsForUnknownSite().forEach { assertEquals(HttpStatus.UNAUTHORIZED, execute(it, null).first, "${it.method} ${it.path}") }
    }
}
