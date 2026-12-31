package de.sambalmueslie.openevent.gateway.external

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.google.zxing.BinaryBitmap
import com.google.zxing.client.j2se.BufferedImageLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.notification.TicketContent
import de.sambalmueslie.openevent.core.module.event.notification.TicketMailService
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateStatus
import de.sambalmueslie.openevent.core.module.event.participant.db.ParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketCheckInService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketPdfService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketCheckInRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketRevokeRequest
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketSettings
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.module.event.ticket.cancel.TicketCancelService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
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
import io.mockk.mockk
import io.mockk.slot
import io.mockk.spyk
import jakarta.inject.Inject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.PDFRenderer
import org.apache.pdfbox.text.PDFTextStripper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.UUID

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
class ExternalTicketTest : TimeBasedTest() {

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
    lateinit var participantRepository: ParticipantRepository

    @Inject
    lateinit var ticketService: TicketService

    @Inject
    lateinit var settingsService: TicketSettingsService

    @Inject
    lateinit var checkInService: TicketCheckInService

    @Inject
    lateinit var pdfService: TicketPdfService

    @Inject
    lateinit var cancelService: TicketCancelService

    @Inject
    lateinit var moduleService: ModuleService

    private val mapper = ObjectMapper()
    private lateinit var owner: Account
    private lateinit var guest: Account
    private lateinit var event: Event
    private lateinit var registration: Registration

    @BeforeEach
    fun setup() {
        val key = System.nanoTime()
        owner = accountStorage.create(AccountTestData.accountRequest(externalId = "ext-ticket-owner-$key"))
        guest = accountStorage.create(AccountTestData.accountRequest(externalId = "ext-ticket-guest-$key"))
        event = EventTestData.create(eventService, owner)
        registration = registrationService.updateByEvent(owner, event, RegistrationTestData.updateRequest(5, ticketsEnabled = true))
        registrationService.addParticipant(guest, registration.id, guest, ParticipantTestData.participateRequest(3, names = listOf("", "Mia & Max")))
    }

    @AfterEach
    fun enableModule() {
        moduleService.setEnabled(EventModule.KEY, true)
    }

    private fun token(account: Account = guest) = participantRepository.findByRegistrationIdAndAccountId(registration.id, account.id)!!.cancelToken

    private fun tickets(status: TicketStatus = TicketStatus.VALID): List<Ticket> = ticketService.get(registration).filter { it.status == status }

    private fun execute(request: HttpRequest<*>): Pair<HttpStatus, JsonNode> = try {
        val response = client.toBlocking().exchange(request, String::class.java)
        response.status to mapper.readTree(response.body() ?: "{}")
    } catch (e: HttpClientResponseException) {
        e.status to mapper.createObjectNode()
    }

    private fun get(token: String) = execute(HttpRequest.GET<Any>("/api/external/ticket/$token"))

    private fun cancel(token: String, vararg ids: Long) = execute(HttpRequest.POST("/api/external/ticket/$token/cancel", TicketRevokeRequest(ids.toSet())))

    @Test
    fun linkReturnsTicketsWithoutLogin() {
        val token = token()
        assertEquals(token, UUID.fromString(token).toString())
        val (status, booking) = get(token)
        assertEquals(HttpStatus.OK, status)
        assertEquals(event.title, booking["title"].asText())
        assertTrue(booking["cancelable"].asBoolean())
        assertEquals(tickets().map { it.code }, booking["tickets"].map { it["code"].asText() })
        assertFalse(booking.toString().contains(tickets().first().token))
        assertEquals(3, tickets().size)

        val first = tickets().first()
        val (_, remaining) = cancel(token, first.id)
        assertEquals(2, remaining["tickets"].size())
        assertEquals(listOf(first.id), tickets(TicketStatus.CANCELED).map { it.id })

        val (done, empty) = cancel(token, *tickets().map { it.id }.toLongArray())
        assertEquals(HttpStatus.OK, done)
        assertEquals(0, empty["tickets"].size())
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        assertEquals(HttpStatus.NOT_FOUND, get(token).first)
    }

    private fun changeSize(token: String, size: Int) = execute(HttpRequest.PUT("/api/external/ticket/$token/size", mapOf("value" to size)))

    @Test
    fun simultaneousRegistrationsDoNotOverbook() {
        val guests = (1..8).map { accountStorage.create(AccountTestData.accountRequest(externalId = "ext-parallel-$it-${System.nanoTime()}")) }
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(guests.size)
        try {
            val results = guests.map { account ->
                pool.submit<ParticipateStatus?> {
                    start.await()
                    registrationService.addParticipant(account, registration.id, account, ParticipantTestData.participateRequest(1))?.status
                }
            }
            start.countDown()
            assertEquals(2, results.map { it.get(60, TimeUnit.SECONDS) }.count { it == ParticipateStatus.ACCEPTED })
        } finally {
            pool.shutdownNow()
        }
        assertEquals(5, registrationService.getParticipants(registration.id).filter { !it.waitingList }.sumOf { it.size })
        assertEquals(5, tickets().size)
    }

    @Test
    fun linkChangesTheSizeWithoutTickets() {
        assertFalse(get(token()).second["sizeChangeable"].asBoolean())
        assertEquals(HttpStatus.BAD_REQUEST, changeSize(token(), 1).first)

        registration = registrationService.updateByEvent(owner, event, RegistrationTestData.updateRequest(5, ticketsEnabled = false))
        val token = token()
        val booking = get(token).second
        assertEquals(listOf(3, 5), listOf("size", "maxSize").map { booking[it].asInt() })
        assertTrue(booking["cancelable"].asBoolean() && booking["sizeChangeable"].asBoolean())
        assertEquals(HttpStatus.BAD_REQUEST, changeSize(token, 6).first)
        assertEquals(HttpStatus.BAD_REQUEST, changeSize(token, -1).first)
        assertEquals(4, changeSize(token, 4).second["size"].asInt())
        assertEquals(4, registrationService.getParticipants(registration.id).single().size)

        every { provider.now() } returns event.start.plusHours(1)
        assertEquals(HttpStatus.BAD_REQUEST, changeSize(token, 1).first)
        every { provider.now() } returns timestamp
        assertEquals(0, changeSize(token, 0).second["size"].asInt())
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        assertEquals(HttpStatus.NOT_FOUND, get(token).first)
    }

    @Test
    fun waitingGuestsCanLeaveByLink() {
        registrationService.addParticipant(owner, registration.id, owner, ParticipantTestData.participateRequest(4))
        val booking = get(token(owner)).second
        assertTrue(booking["waitingList"].asBoolean() && booking["sizeChangeable"].asBoolean())
        assertEquals(4, booking["maxSize"].asInt())
        assertEquals(HttpStatus.OK, changeSize(token(owner), 0).first)
        assertEquals(1, registrationService.getParticipants(registration.id).size)
    }

    @Test
    fun linkOnlyReturnsItsOwnValidTickets() {
        registrationService.addParticipant(owner, registration.id, owner, ParticipantTestData.participateRequest(1))
        val own = tickets().filter { it.participantId != tickets().last().participantId }
        assertEquals(HttpStatus.BAD_REQUEST, cancel(token(), tickets().last().id).first)
        assertEquals(HttpStatus.BAD_REQUEST, cancel(token(), own.first().id, tickets().last().id).first)
        assertEquals(HttpStatus.BAD_REQUEST, cancel(token()).first)
        assertEquals(HttpStatus.NOT_FOUND, get(UUID.randomUUID().toString()).first)

        checkInService.checkIn(owner, registration, TicketCheckInRequest(own.first().token))
        assertEquals(HttpStatus.BAD_REQUEST, cancel(token(), own.first().id).first)
        assertEquals(4, tickets().size)

        moduleService.setEnabled(EventModule.KEY, false)
        assertEquals(HttpStatus.NOT_FOUND, get(token()).first)
    }

    @Test
    fun linkRespectsTheDeadline() {
        val participant = registrationService.getParticipants(registration.id).first()
        settingsService.set(registration, TicketSettings(cancelMinutes = null))
        assertFalse(get(token()).second["cancelable"].asBoolean())
        assertEquals(HttpStatus.BAD_REQUEST, cancel(token(), tickets().first().id).first)
        assertNull(cancelService.createLink(registration, participant))

        settingsService.set(registration, TicketSettings(cancelMinutes = 60))
        assertTrue(get(token()).second["cancelable"].asBoolean())
        every { provider.now() } returns event.start
        assertEquals(HttpStatus.BAD_REQUEST, cancel(token(), tickets().first().id).first)
        assertEquals(3, tickets().size)
    }

    @Test
    fun pdfContainsOnePagePerTicketWithReadableQrCode() {
        settingsService.set(registration, TicketSettings(admissionMinutes = 30))
        Loader.loadPDF(pdfService.create(registration, tickets(), eventService.getLocation(registration.eventId))!!).use { document ->
            assertEquals(3, document.numberOfPages)
            val text = PDFTextStripper().getText(document)
            (tickets().map { it.code } + listOf("Mia & Max", "Ticket 3 von 3", "Einlass ab")).forEach { assertTrue(text.contains(it), "$it missing in $text") }
            val image = PDFRenderer(document).renderImageWithDPI(1, 150f)
            val code = QRCodeReader().decode(BinaryBitmap(HybridBinarizer(BufferedImageLuminanceSource(image))))
            assertEquals(tickets()[1].token, code.text)
        }
        assertNull(pdfService.create(registration, emptyList(), null))
    }

    @Test
    fun mailContainsPdfAndLinkForTheGuestOnly() {
        val notifications = mockk<NotificationService>()
        val sent = slot<NotificationEvent<TicketContent>>()
        val participant = registrationService.getParticipants(registration.id).first()
        every { notifications.processPersonal(capture(sent), any()) } returns true
        val links = spyk(cancelService)
        every { links.createLink(any(), any()) } returns "https://test/ticket/${token()}"
        val service = TicketMailService(notifications, ticketService, settingsService, pdfService, links)
        val location = eventService.getLocation(event.id)!!

        assertTrue(service.send(guest, event, location, registration, participant))
        assertEquals(listOf("tickets.pdf", "invitation.ics"), sent.captured.attachments.map { it.name })
        assertEquals("https://test/ticket/${token()}", sent.captured.content.cancelLink)
        assertEquals(3, sent.captured.content.amount)
        assertFalse(service.send(guest, event, location, registration.copy(ticketsEnabled = false), participant))
        every { notifications.processPersonal(any<NotificationEvent<TicketContent>>(), any()) } throws IllegalStateException("mail")
        assertFalse(service.send(guest, event, location, registration, participant))
    }
}
