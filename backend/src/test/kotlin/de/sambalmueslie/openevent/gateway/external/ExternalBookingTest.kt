package de.sambalmueslie.openevent.gateway.external

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.ExternalParticipantExpireService
import de.sambalmueslie.openevent.core.module.event.participant.api.ExternalParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ExternalParticipantConfirmRequest
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantData
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantRepository
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.share.ShareCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.ParticipantTestData
import de.sambalmueslie.openevent.testdata.RegistrationTestData
import io.micronaut.context.annotation.Property
import io.micronaut.http.HttpRequest
import io.micronaut.http.HttpStatus
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.exceptions.HttpClientResponseException
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
class ExternalBookingTest : TimeBasedTest() {

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var eventService: EventCrudService

    @Inject
    lateinit var shareService: ShareCrudService

    @Inject
    lateinit var registrationService: RegistrationCrudService

    @Inject
    lateinit var settingsService: TicketSettingsService

    @Inject
    lateinit var ticketService: TicketService

    @Inject
    lateinit var participantRepository: ParticipantRepository

    @Inject
    lateinit var externalRepository: ExternalParticipantRepository

    @Inject
    lateinit var expireService: ExternalParticipantExpireService

    private val mapper = ObjectMapper()
    private val key = System.nanoTime()
    private lateinit var start: LocalDateTime
    private lateinit var owner: Account
    private lateinit var event: Event
    private lateinit var registration: Registration
    private lateinit var share: String

    @BeforeEach
    fun setup() {
        start = LocalDateTime.of(2023, 9, 1, 12, 0)
        setTime(0)
        owner = account("owner")
        event = EventTestData.create(eventService, owner)
        registration = registrationService.updateByEvent(owner, event, RegistrationTestData.updateRequest(5, ticketsEnabled = true))
        share = shareService.setEnabled(owner, event, PatchRequest(true))!!.id
    }

    private fun setTime(minutes: Long) = every { provider.now() } returns start.plusMinutes(minutes)

    private fun account(name: String) = accountStorage.create(AccountTestData.accountRequest(externalId = "ext-booking-$name-$key"))

    private fun email(name: String) = "$name-$key@test.local"

    private fun execute(request: HttpRequest<*>): Pair<HttpStatus, JsonNode> = try {
        val response = client.toBlocking().exchange(request, String::class.java)
        response.status to mapper.readTree(response.body() ?: "{}")
    } catch (e: HttpClientResponseException) {
        e.status to mapper.createObjectNode()
    }

    private fun request(name: String, size: Long, privacy: Boolean = true, names: List<String> = emptyList()): HttpStatus {
        val body = ExternalParticipantAddRequest("Paula", "Gast", email(name), "", "", size, privacy, names)
        return execute(HttpRequest.POST("/api/external/event/$share/participant", body)).first
    }

    private fun pending(name: String): ExternalParticipantData? = externalRepository.findByEventIdAndEmail(event.id, email(name))

    private fun confirm(data: ExternalParticipantData, code: String = data.code): String {
        return execute(HttpRequest.POST("/api/external/event/$share/participant/${data.id}/confirm", ExternalParticipantConfirmRequest(code))).second["status"].asText()
    }

    private fun public() = execute(HttpRequest.GET<Any>("/api/external/event/$share")).second

    private fun book(account: Account, size: Long) = registrationService.addParticipant(account, registration.id, account, ParticipantTestData.participateRequest(size))!!.status.name

    private fun waiting(account: Account) = registrationService.getParticipants(registration.id).first { it.author.id == account.id }.waitingList

    @Test
    fun ticketsNeedPrivacyConfirmationAndValidNames() {
        settingsService.set(registration, TicketSettings(admissionMinutes = 30, maxPerRegistration = 3))
        val event = public()
        assertTrue(event["ticketsEnabled"].asBoolean())
        assertTrue(event["waitingListAllowed"].asBoolean())
        assertEquals(30, event["admissionMinutes"].asInt())

        assertEquals(HttpStatus.BAD_REQUEST, request("a", 2, privacy = false))
        assertEquals(HttpStatus.BAD_REQUEST, request("a", 4))
        assertEquals(HttpStatus.BAD_REQUEST, request("a", 1, names = listOf("A", "B")))
        assertNull(pending("a"))

        registrationService.updateByEvent(owner, this.event, RegistrationTestData.updateRequest(5, ticketsEnabled = false))
        assertEquals(HttpStatus.OK, request("a", 2, privacy = false))
        assertFalse(pending("a")!!.placesHeld)
        assertEquals(start.plusHours(24), pending("a")!!.expires)
    }

    @Test
    fun confirmedGuestGetsNamedTickets() {
        assertEquals(HttpStatus.OK, request("a", 2, names = listOf("Paula Gast", "Mia")))
        val data = pending("a")!!
        assertEquals(start.plusMinutes(30), data.expires)
        assertTrue(data.format().endsWith("2023 14:30"), data.format())
        assertEquals(3, public()["remainingSpace"].asInt())

        setTime(10)
        assertEquals("FAILED", confirm(data, "1"))
        assertEquals("ACCEPTED", confirm(data))
        assertEquals(listOf("Paula Gast", "Mia"), ticketService.get(registration).map { it.name })
        val guest = accountService.findByEmail(email("a"))!!
        assertEquals(start, participantRepository.findByRegistrationIdAndAccountId(registration.id, guest.id)!!.privacyConfirmed)
        assertNull(pending("a"))
        assertEquals(3, public()["remainingSpace"].asInt())
        assertEquals("FAILED", confirm(data))
    }

    @Test
    fun heldPlacesAreNotGivenToOthers() {
        val first = account("first")
        val second = account("second")
        assertEquals("ACCEPTED", book(first, 3))
        assertEquals(HttpStatus.OK, request("a", 2))
        assertEquals(0, public()["remainingSpace"].asInt())
        assertEquals("WAITING_LIST", book(second, 1))
        registrationService.promoteWaitlisted(owner, registration)
        assertTrue(waiting(second))
        assertFalse(waiting(first))

        assertEquals("ACCEPTED", confirm(pending("a")!!))
        registrationService.promoteWaitlisted(owner, registration)
        assertTrue(waiting(second))
        assertFalse(waiting(accountService.findByEmail(email("a"))!!))
        assertEquals(5, ticketService.countValid(registration))
    }

    @Test
    fun expiredHoldsAreReleasedToTheWaitingList() {
        val first = account("first")
        val second = account("second")
        book(first, 3)
        request("a", 2)
        val data = pending("a")!!
        assertEquals("WAITING_LIST", book(second, 2))

        setTime(29)
        expireService.detectExpiredExternalParticipants()
        assertTrue(waiting(second))

        setTime(30)
        assertEquals(2, public()["remainingSpace"].asInt())
        assertEquals("FAILED", confirm(data))
        expireService.detectExpiredExternalParticipants()
        assertNull(pending("a"))
        assertFalse(waiting(second))
        assertEquals(5, ticketService.countValid(registration))
    }

    @Test
    fun fullEventsLeadToTheWaitingListOrAreRejected() {
        book(account("first"), 4)
        assertEquals(HttpStatus.OK, request("a", 2))
        assertFalse(pending("a")!!.placesHeld)
        assertEquals(1, public()["remainingSpace"].asInt())
        assertEquals("WAITING_LIST", confirm(pending("a")!!))

        settingsService.set(registration, TicketSettings(waitingList = false))
        assertEquals(HttpStatus.BAD_REQUEST, request("b", 2))
        assertNull(pending("b"))
    }

    @Test
    fun repeatedRequestReplacesTheOldOne() {
        book(account("first"), 3)
        request("a", 2)
        val old = pending("a")!!
        book(account("second"), 1)

        setTime(5)
        request("a", 1)
        assertEquals(old.id, pending("a")!!.id)

        setTime(11)
        request("a", 2, names = listOf("Neu"))
        val replaced = pending("a")!!
        assertNotEquals(old.id, replaced.id)
        assertTrue(replaced.placesHeld)
        assertEquals(start.plusMinutes(41), replaced.expires)
        assertEquals("FAILED", confirm(old))
        assertEquals("ACCEPTED", confirm(replaced))
    }

    @Test
    fun tooManyWrongCodesReleaseThePlaces() {
        request("a", 5)
        val data = pending("a")!!
        val second = account("second")
        assertEquals("WAITING_LIST", book(second, 1))
        repeat(6) { assertEquals("FAILED", confirm(data, "1")) }
        assertNull(pending("a"))
        assertFalse(waiting(second))
    }

    @Test
    fun eventWithPendingGuestsCanBeDeleted() {
        request("a", 1)
        assertEquals(event.id, eventService.delete(owner, event.id)?.id)
        assertNull(pending("a"))
    }

    @Test
    fun termsAreAvailableWithoutLogin() {
        val (status, terms) = execute(HttpRequest.GET<Any>("/api/external/settings/terms"))
        assertEquals(HttpStatus.OK, status)
        assertTrue(terms.has("text"))
    }
}
