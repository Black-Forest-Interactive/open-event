package de.sambalmueslie.openevent.gateway.portal

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.db.AuditLogEntryRepository
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.ParticipantTestData
import de.sambalmueslie.openevent.testdata.RegistrationTestData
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
import io.mockk.every
import jakarta.inject.Inject
import jakarta.inject.Singleton
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono
import java.util.concurrent.Callable
import java.util.concurrent.Executors

private const val TICKET_USER_HEADER = "X-Test-Ticket-User"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.ticket-controller", value = "true")
class TicketControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.ticket-controller")
    class TicketAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val user = request.headers[TICKET_USER_HEADER] ?: return Mono.empty()
            val roles = when (user) {
                "ticket-none" -> emptyArray()
                "ticket-admin" -> arrayOf("registration.admin")
                else -> arrayOf("registration.read", "registration.write")
            }
            return Mono.just(getAuthentication("$user@test.de", user, true, *roles))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var eventService: EventCrudService

    @Inject
    lateinit var registrationService: RegistrationCrudService

    @Inject
    lateinit var auditRepository: AuditLogEntryRepository

    @Inject
    lateinit var moduleService: ModuleService

    private val mapper = ObjectMapper()

    private lateinit var owner: Account
    private lateinit var guest: Account
    private lateinit var event: Event
    private lateinit var registration: Registration
    private lateinit var url: String

    private fun account(name: String) = accountStorage.findByExternalId(name) ?: accountStorage.create(AccountTestData.accountRequest(externalId = name))

    @BeforeEach
    fun setup() {
        owner = account("ticket-owner")
        guest = account("ticket-guest")
        account("ticket-other")
        account("ticket-none")
        event = eventService.create(owner, EventTestData.createRequest(location = null, registration = RegistrationTestData.updateRequest(4)))
        registration = registrationService.findByEvent(event)!!
        url = "/api/portal/registration/${registration.id}/ticket"
        registrationService.addParticipant(guest, registration.id, guest, ParticipantTestData.participateRequest(3))
    }

    @AfterEach
    fun enableModule() {
        moduleService.setEnabled(EventModule.KEY, true)
    }

    private fun execute(request: MutableHttpRequest<*>, user: String): Pair<HttpStatus, JsonNode> {
        return try {
            val response = client.toBlocking().exchange(request.header(TICKET_USER_HEADER, user), String::class.java)
            response.status to mapper.readTree(response.body() ?: "{}")
        } catch (e: HttpClientResponseException) {
            e.status to mapper.createObjectNode()
        }
    }

    private fun get(path: String, user: String) = execute(HttpRequest.GET<Any>(url + path), user)
    private fun put(path: String, body: Any, user: String) = execute(HttpRequest.PUT(url + path, body), user)
    private fun delete(path: String, user: String) = execute(HttpRequest.DELETE<Any>(url + path), user)
    private fun checkIn(code: String, user: String = "ticket-owner") = execute(HttpRequest.POST("$url/check-in", mapOf("code" to code)), user)
    private fun checkInAt(code: String, entrance: String) = execute(HttpRequest.POST("$url/check-in", mapOf("code" to code, "entrance" to entrance)), "ticket-owner")
    private fun own() = get("/own", "ticket-guest").second.toList()

    @Test
    fun backofficeListsAndRevokesTickets() {
        account("ticket-admin")
        url = "/api/backoffice/registration/${registration.id}/ticket"
        listOf("ticket-owner", "ticket-guest", "ticket-none").forEach {
            assertEquals(HttpStatus.UNAUTHORIZED, get("", it).first)
            assertEquals(HttpStatus.UNAUTHORIZED, execute(HttpRequest.POST("$url/revoke", mapOf("ticketIds" to listOf(1))), it).first)
        }
        val (status, all) = get("", "ticket-admin")
        assertEquals(HttpStatus.OK, status)
        assertEquals(3, all.size())
        assertTrue(all.all { it["token"].asText().isEmpty() })

        val revoked = all.take(2).map { it["id"].asLong() }
        val (done, result) = execute(HttpRequest.POST("$url/revoke", mapOf("ticketIds" to revoked)), "ticket-admin")
        assertEquals(HttpStatus.OK, done)
        assertEquals(setOf("REVOKED"), result.map { it["status"].asText() }.toSet())
        assertTrue(result.all { it["token"].asText().isEmpty() })
        assertEquals(1, registrationService.getParticipants(registration.id).single().size)
        assertEquals(HttpStatus.BAD_REQUEST, execute(HttpRequest.POST("$url/revoke", mapOf("ticketIds" to revoked)), "ticket-admin").first)
        assertTrue(auditRepository.findAll().any { it.source == "BACKOFFICE Ticket API" && it.referenceId == registration.id.toString() })
    }

    @Test
    fun ticketsAreOnlyVisibleToGuestAndOrganizer() {
        assertEquals(3, own().size)
        assertTrue(own().all { it["token"].asText().isNotEmpty() })
        assertEquals(0, get("/own", "ticket-other").second.size())

        val (status, all) = get("", "ticket-owner")
        assertEquals(HttpStatus.OK, status)
        assertEquals(own().map { it["code"] }, all.map { it["code"] })
        assertTrue(all.all { it["token"].asText().isEmpty() })
        assertEquals(HttpStatus.FORBIDDEN, get("", "ticket-guest").first)
        assertEquals(HttpStatus.FORBIDDEN, get("", "ticket-other").first)
        assertEquals(HttpStatus.UNAUTHORIZED, get("/own", "ticket-none").first)
    }

    @Test
    fun ticketsCanBeNamed() {
        val id = own()[1]["id"].asLong()
        val named = put("/$id/name", mapOf("name" to " Kim Muster "), "ticket-guest").second
        assertEquals("Kim Muster", named["name"].asText())
        assertEquals(own()[1]["token"], named["token"])

        val byOwner = put("/$id/name", mapOf("name" to "Kim Beispiel"), "ticket-owner").second
        assertEquals("Kim Beispiel", byOwner["name"].asText())
        assertEquals("", byOwner["token"].asText())

        assertEquals(HttpStatus.FORBIDDEN, put("/$id/name", mapOf("name" to "Fremd"), "ticket-other").first)
        listOf("", "<b>", "x".repeat(256)).forEach { assertEquals(HttpStatus.BAD_REQUEST, put("/$id/name", mapOf("name" to it), "ticket-guest").first) }
        assertEquals("Kim Beispiel", own()[1]["name"].asText())
    }

    @Test
    fun singleTicketsCanBeReturned() {
        val ids = own().map { it["id"].asLong() }
        assertEquals(HttpStatus.FORBIDDEN, delete("/${ids[0]}", "ticket-other").first)

        assertEquals("CANCELED", delete("/${ids[0]}", "ticket-guest").second["status"].asText())
        assertEquals(2, registrationService.getParticipants(registration.id).single().size)
        assertEquals(HttpStatus.BAD_REQUEST, delete("/${ids[0]}", "ticket-guest").first)
        assertEquals(HttpStatus.BAD_REQUEST, put("/${ids[0]}/name", mapOf("name" to "Kim"), "ticket-guest").first)

        assertEquals("REVOKED", delete("/${ids[1]}", "ticket-owner").second["status"].asText())
        assertEquals(listOf("CANCELED", "REVOKED", "VALID"), own().map { it["status"].asText() })

        assertEquals("CANCELED", delete("/${ids[2]}", "ticket-guest").second["status"].asText())
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        assertEquals(3, get("", "ticket-owner").second.size())
    }

    @Test
    fun guestsReturnSeveralTicketsAtOnce() {
        fun giveBack(ids: List<Long>, user: String = "ticket-guest") = execute(HttpRequest.POST("$url/return", mapOf("ticketIds" to ids)), user)
        val ids = own().map { it["id"].asLong() }
        assertEquals(HttpStatus.NOT_FOUND, giveBack(ids.take(2), "ticket-other").first)
        assertEquals(HttpStatus.UNAUTHORIZED, giveBack(ids.take(2), "ticket-none").first)
        assertEquals(listOf("CANCELED", "CANCELED"), giveBack(ids.take(2)).second.map { it["status"].asText() })
        assertEquals(1, registrationService.getParticipants(registration.id).single().size)
    }

    @Test
    fun ownTicketsCanBeDownloaded() {
        fun download(user: String) = client.toBlocking().exchange(HttpRequest.GET<Any>("$url/own/pdf").header(TICKET_USER_HEADER, user), ByteArray::class.java)
        val response = download("ticket-guest")
        assertTrue(response.header("Content-Disposition")!!.contains("tickets.pdf"))
        assertEquals("%PDF", String(response.body()!!.copyOf(4)))
        assertEquals(HttpStatus.NOT_FOUND, get("/own/pdf", "ticket-other").first)
    }

    private fun revoke(ids: List<Long>, user: String = "ticket-owner") = execute(HttpRequest.POST("$url/revoke", mapOf("ticketIds" to ids)), user)

    @Test
    fun organizerRevokesSelectedTickets() {
        val other = accountStorage.findByExternalId("ticket-other")!!
        registrationService.addParticipant(other, registration.id, other, ParticipantTestData.participateRequest(1))
        val tickets = get("", "ticket-owner").second.toList()
        val ids = tickets.map { it["id"].asLong() }

        listOf("ticket-guest", "ticket-other").forEach { assertEquals(HttpStatus.FORBIDDEN, revoke(ids, it).first) }
        assertEquals(HttpStatus.BAD_REQUEST, revoke(emptyList()).first)
        assertEquals(HttpStatus.BAD_REQUEST, revoke(listOf(ids[0], 999999)).first)
        checkIn(tickets[0]["code"].asText())
        assertEquals(HttpStatus.BAD_REQUEST, revoke(ids).first)
        assertTrue(get("", "ticket-owner").second.all { it["status"].asText() == "VALID" })

        val (status, revoked) = revoke(ids.drop(1))
        assertEquals(HttpStatus.OK, status)
        assertEquals(ids.drop(1), revoked.map { it["id"].asLong() })
        assertTrue(revoked.all { it["status"].asText() == "REVOKED" && it["token"].asText().isEmpty() })
        val remaining = registrationService.getParticipants(registration.id).single()
        assertEquals(guest.id, remaining.author.id)
        assertEquals(1, remaining.size)
        assertEquals(HttpStatus.BAD_REQUEST, revoke(listOf(ids[1])).first)
    }

    @Test
    fun ticketsAreCheckedInOnce() {
        val (first, second, third) = own()
        val (status, result) = checkIn(first["token"].asText())
        assertEquals(HttpStatus.OK, status)
        assertEquals("CHECKED_IN", result["status"].asText())
        assertEquals(first["code"], result["ticket"]["code"])
        assertEquals("", result["ticket"]["token"].asText())
        assertEquals(first["name"], result["bookedBy"])
        assertEquals(listOf(1, 3), listOf(result["position"].asInt(), result["amount"].asInt()))
        assertEquals(mapper.valueToTree<JsonNode>(mapOf("valid" to 3, "checkedIn" to 1)), mapper.readTree(result["admission"].toString()))

        val again = checkIn(first["token"].asText()).second
        assertEquals("ALREADY_CHECKED_IN", again["status"].asText())
        assertEquals(result["ticket"]["checkedIn"], again["ticket"]["checkedIn"])

        assertEquals("CHECKED_IN", checkIn(" ${second["code"].asText().lowercase()} ").second["status"].asText())
        assertEquals("CHECKED_IN", checkIn(third["code"].asText().takeLast(4)).second["status"].asText())
        assertEquals(3, get("/check-in", "ticket-owner").second["checkedIn"].asInt())
    }

    @Test
    fun invalidTicketsAreNotCheckedIn() {
        val ticket = own()[0]
        delete("/${ticket["id"].asLong()}", "ticket-guest")
        val canceled = checkIn(ticket["token"].asText()).second
        assertEquals("NOT_VALID", canceled["status"].asText())
        assertEquals("CANCELED", canceled["ticket"]["status"].asText())
        assertTrue(canceled["ticket"]["checkedIn"].isMissingOrNull())

        val other = eventService.create(owner, EventTestData.createRequest(location = null, registration = RegistrationTestData.updateRequest(4)))
        val otherId = registrationService.findByEvent(other)!!.id
        registrationService.addParticipant(guest, otherId, guest, ParticipantTestData.participateRequest(1))
        val foreign = own()[1]
        url = "/api/portal/registration/$otherId/ticket"
        listOf(foreign["token"].asText(), foreign["code"].asText(), "", "unbekannt", "99").forEach {
            val result = checkIn(it).second
            assertEquals("UNKNOWN", result["status"].asText())
            assertTrue(result["ticket"].isMissingOrNull())
        }
        assertEquals(0, get("/check-in", "ticket-owner").second["checkedIn"].asInt())
    }

    @Test
    fun checkInBelongsToTheOrganizer() {
        val ticket = own()[0]
        listOf("ticket-guest", "ticket-other").forEach {
            assertEquals(HttpStatus.FORBIDDEN, checkIn(ticket["token"].asText(), it).first)
            assertEquals(HttpStatus.FORBIDDEN, get("/check-in", it).first)
            assertEquals(HttpStatus.FORBIDDEN, delete("/${ticket["id"].asLong()}/check-in", it).first)
        }
        assertEquals(HttpStatus.UNAUTHORIZED, checkIn(ticket["token"].asText(), "ticket-none").first)
        assertTrue(own()[0]["checkedIn"].isMissingOrNull())
    }

    @Test
    fun checkInCanBeReverted() {
        val id = own()[0]["id"].asLong()
        assertEquals(HttpStatus.BAD_REQUEST, delete("/$id/check-in", "ticket-owner").first)
        checkIn(own()[0]["token"].asText())
        val (status, ticket) = delete("/$id/check-in", "ticket-owner")
        assertEquals(HttpStatus.OK, status)
        assertEquals("", ticket["token"].asText())
        assertEquals(0, get("/check-in", "ticket-owner").second["checkedIn"].asInt())
        assertEquals("CHECKED_IN", checkIn(own()[0]["token"].asText()).second["status"].asText())
        assertEquals(HttpStatus.NOT_FOUND, delete("/999999/check-in", "ticket-owner").first)
    }

    @Test
    fun entranceIsStoredWithTheFirstScan() {
        val (first, second) = own()
        val token = first["token"].asText()
        listOf("<b>", "x".repeat(256)).forEach { assertEquals(HttpStatus.BAD_REQUEST, checkInAt(token, it).first) }
        assertEquals("Eingang 1", checkInAt(token, " Eingang 1 ").second["ticket"]["entrance"].asText())
        val again = checkInAt(token, "Eingang 2").second
        assertEquals(listOf("ALREADY_CHECKED_IN", "Eingang 1"), listOf(again["status"].asText(), again["ticket"]["entrance"].asText()))
        assertEquals("", checkIn(second["token"].asText()).second["ticket"]["entrance"].asText())
        assertEquals("", delete("/${first["id"].asLong()}/check-in", "ticket-owner").second["entrance"].asText())
    }

    @Test
    fun checkedInGuestsCannotCancel() {
        checkIn(own()[1]["token"].asText())
        assertThrows(InvalidRequestException::class.java) { registrationService.removeParticipant(guest, registration.id, guest) }
        registrationService.changeParticipant(guest, registration.id, guest, ParticipantTestData.participateRequest(1))
        assertEquals(listOf("CANCELED", "VALID", "CANCELED"), own().map { it["status"].asText() })
        assertEquals(HttpStatus.BAD_REQUEST, delete("/${own()[1]["id"].asLong()}", "ticket-guest").first)
    }

    @Test
    fun parallelScansCheckInOnlyOnce() {
        val token = own()[0]["token"].asText()
        val executor = Executors.newFixedThreadPool(4)
        val results = try {
            executor.invokeAll(List(8) { Callable { checkIn(token).second["status"].asText() } }).map { it.get() }
        } finally {
            executor.shutdown()
        }
        assertEquals(1, results.count { it == "CHECKED_IN" })
        assertEquals(7, results.count { it == "ALREADY_CHECKED_IN" })
    }

    @Test
    fun auditLogContainsNoToken() {
        val ticket = own()[0]
        val id = ticket["id"].asLong()
        val token = ticket["token"].asText()
        put("/$id/name", mapOf("name" to "Kim Muster"), "ticket-guest")
        checkIn(token)
        delete("/$id/check-in", "ticket-owner")
        delete("/$id", "ticket-guest")
        assertEquals(token, own()[0]["token"].asText())
        val entries = auditRepository.findAll().filter { it.action.name.startsWith("REGISTRATION_TICKET") }
        assertTrue(entries.size >= 4)
        assertTrue(entries.none { it.toString().contains(token) })
    }

    private fun JsonNode?.isMissingOrNull() = this == null || isNull || isMissingNode

    @Test
    fun ticketsOfAnotherRegistrationAreNotFound() {
        val id = own()[0]["id"].asLong()
        val other = eventService.create(owner, EventTestData.createRequest(location = null))
        url = "/api/portal/registration/${registrationService.findByEvent(other)!!.id}/ticket"
        assertEquals(HttpStatus.NOT_FOUND, delete("/$id", "ticket-owner").first)
        assertEquals(HttpStatus.NOT_FOUND, put("/$id/name", mapOf("name" to "Kim"), "ticket-owner").first)
    }

    @Test
    fun settingsBelongToTheOrganizer() {
        val settings = mapOf("waitingList" to false, "cancelMinutes" to 120, "admissionMinutes" to 30, "maxPerRegistration" to 4)
        assertEquals(HttpStatus.FORBIDDEN, put("/settings", settings, "ticket-guest").first)
        assertEquals(HttpStatus.BAD_REQUEST, put("/settings", settings + ("cancelMinutes" to -1), "ticket-owner").first)
        assertEquals(HttpStatus.OK, put("/settings", settings, "ticket-owner").first)
        assertEquals(mapper.valueToTree<JsonNode>(settings), get("/settings", "ticket-guest").second)

        every { provider.now() } returns event.start.minusHours(3)
        val id = own()[0]["id"].asLong()
        assertEquals(HttpStatus.BAD_REQUEST, delete("/$id", "ticket-guest").first)
        assertEquals("REVOKED", delete("/$id", "ticket-owner").second["status"].asText())
    }

    @Test
    fun endpointsNeedTheModule() {
        moduleService.setEnabled(EventModule.KEY, false)
        assertEquals(HttpStatus.NOT_FOUND, get("/own", "ticket-guest").first)
    }
}
