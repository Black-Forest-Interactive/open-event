package de.sambalmueslie.openevent.gateway

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledReason
import de.sambalmueslie.openevent.integration.getAuthentication
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.security.authentication.Authentication
import io.micronaut.security.filters.AuthenticationFetcher
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

private const val USER_HEADER = "X-Test-User"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.account-filter", value = "true")
class AccountFilterTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.account-filter")
    class TestAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val user = request.headers[USER_HEADER] ?: return Mono.empty()
            return Mono.just(getAuthentication("filter@test.de", user, user != "unverified", "account.read", "account.admin"))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var service: AccountCrudService

    private fun get(path: String, user: String): Pair<Int, String> {
        return try {
            client.toBlocking().exchange(HttpRequest.GET<Any>(path).header(USER_HEADER, user), String::class.java).let { Pair(it.code(), "") }
        } catch (e: HttpClientResponseException) {
            Pair(e.code(), e.response.getBody(String::class.java).orElse(""))
        }
    }

    @Test
    fun unverifiedAndDisabledAccountsAreRejected() {
        val portal = "/api/portal/account/validate?lang=de"
        listOf(portal, "/api/backoffice/account/validate?lang=de", "/api/portal/menu").forEach {
            assertEquals(Pair(403, "{\"code\":\"EMAIL_NOT_VERIFIED\"}"), get(it, "unverified"), it)
        }
        assertNull(service.findByExternalId("unverified"))

        assertEquals(200, get(portal, "filter-id").first)
        val account = service.findByExternalId("filter-id")!!
        val system = service.getSystemAccount()
        service.disable(system, account.id, AccountDisableRequest(AccountDisabledReason.MISUSE, " Notiz "))
        listOf("filter-id", "filter-second-id").forEach { assertEquals(Pair(403, "{\"code\":\"ACCOUNT_DISABLED\"}"), get(portal, it), it) }
        assertNull(service.findByExternalId("filter-second-id"))
        service.enable(system, account.id)
        assertEquals(200, get(portal, "filter-id").first)
        service.delete(system, account.id)
        assertTrue(service.findByExternalId("filter-id") == null)
    }
}
