package de.sambalmueslie.openevent.gateway.portal

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.participant.api.ExternalParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ExternalParticipantConfirmRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipantAddRequest
import de.sambalmueslie.openevent.core.module.event.participant.api.ParticipateRequest
import de.sambalmueslie.openevent.core.module.event.participant.db.ExternalParticipantRepository
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.share.ShareCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketPdfService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.module.eventvenue.EventPlaceService
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventPlaceRepository
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockType
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutCopyRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeatChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeatType
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.backoffice.site.VenueLayoutGuardService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.RegistrationTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.context.annotation.Property
import io.micronaut.context.annotation.Requires
import io.micronaut.http.HttpMethod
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
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono
import java.util.concurrent.Callable
import java.util.concurrent.Executors

private const val PLACE_USER_HEADER = "X-Test-Place-User"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.event-place-controller", value = "true")
class EventPlaceControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.event-place-controller")
    class EventPlaceAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val user = request.headers[PLACE_USER_HEADER] ?: return Mono.empty()
            return Mono.just(getAuthentication("$user@test.de", user, true, "event.read", "event.write", "registration.read", "registration.write"))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var roomAccessService: RoomAccessService

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var venueService: VenueCrudService

    @Inject
    lateinit var layoutService: VenueLayoutCrudService

    @Inject
    lateinit var eventService: EventCrudService

    @Inject
    lateinit var registrationService: RegistrationCrudService

    @Inject
    lateinit var ticketService: TicketService

    @Inject
    lateinit var shareService: ShareCrudService

    @Inject
    lateinit var pdfService: TicketPdfService

    @Inject
    lateinit var placeService: EventPlaceService

    @Inject
    lateinit var externalRepository: ExternalParticipantRepository

    @Inject
    lateinit var placeRepository: EventPlaceRepository

    @Inject
    lateinit var layoutGuard: VenueLayoutGuardService

    @Inject
    lateinit var siteGuard: SiteGuardService

    @Inject
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var moduleService: ModuleService

    private val mapper = ObjectMapper()
    private val admin = getAuthentication("place-admin@test.de", "place-admin", true, "site.admin")

    private lateinit var owner: Account
    private lateinit var guest: Account
    private lateinit var other: Account
    private lateinit var site: Site
    private lateinit var room: Room
    private lateinit var venue: Venue
    private lateinit var layout: VenueLayout
    private lateinit var group: Group
    private lateinit var event: Event
    private lateinit var registration: Registration
    private lateinit var seats: Map<String, Long>
    private var standing = 0L

    @BeforeEach
    fun setup() {
        owner = createAccount("place-owner")
        guest = createAccount("place-guest")
        other = createAccount("place-other")
        createAccount("place-admin")
        site = SiteTestData.create(siteService, owner)
        room = roomService.create(owner, site, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, false))
        venue = venueService.create(owner, room, VenueChangeRequest("Kirchsaal", "", VenueStatus.ACTIVE))
        layout = layoutService.create(owner, venue, layoutRequest)
        val blocks = layoutService.getPlan(layout).blocks
        seats = blocks.flatMap { it.seats }.associate { "${it.rowLabel}${it.seatNumber}" to it.id }
        standing = blocks.single { it.type == VenueLayoutBlockType.STANDING }.id
        val area = areaService.create(owner, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        group = groupService.create(owner, GroupChangeRequest(GroupType.TEAM, "Team", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        roomAccessService.assign(room, group)
        permissionSetService.assign(siteService.createPermissionSet(owner, site, PermissionSetChangeRequest("Buchung", "", setOf("room.book"))), owner)
        val start = timeProvider.now().plusDays(1)
        event = eventService.create(owner, EventTestData.createRequest(start = start, finish = start.plusHours(2), registration = RegistrationTestData.updateRequest(8)))
        registration = registrationService.findByEvent(event)!!
    }

    @AfterEach
    fun cleanup() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
        eventService.delete(owner, event.id)
        siteService.delete(owner, site.id)
        groupService.delete(owner, group.id)
    }

    private fun seat(row: String, number: Int, type: VenueLayoutSeatType = VenueLayoutSeatType.BOOKABLE) = VenueLayoutSeatChangeRequest(null, row, number, type, null, null)

    private val layoutRequest = VenueLayoutChangeRequest(
        "Reihen", "", null, null, null, null, listOf(
            VenueLayoutBlockChangeRequest(
                null, VenueLayoutBlockType.SEATED, "Mitte", null, true, 0, 0, 0,
                listOf(seat("A", 1), seat("A", 2), seat("B", 1), seat("B", 2), seat("B", 3), seat("C", 1, VenueLayoutSeatType.WHEELCHAIR), seat("C", 2, VenueLayoutSeatType.USHER))
            ),
            VenueLayoutBlockChangeRequest(null, VenueLayoutBlockType.STANDING, "Hinten", 2, true, 0, 0, 0, emptyList()),
            VenueLayoutBlockChangeRequest(null, VenueLayoutBlockType.STAGE, "Bühne", null, false, 0, 0, 0, emptyList(), 400, 60),
        )
    )

    private fun createAccount(externalId: String) =
        accountStorage.findByExternalId(externalId) ?: accountStorage.create(AccountTestData.accountRequest(name = externalId, externalId = externalId))

    private fun <T : Any> execute(request: MutableHttpRequest<T>, user: String?): Pair<HttpStatus, JsonNode> {
        user?.let { request.header(PLACE_USER_HEADER, it) }
        return try {
            client.toBlocking().exchange<T, String>(request, String::class.java).let { Pair(it.status, mapper.readTree(it.body() ?: "null")) }
        } catch (e: HttpClientResponseException) {
            Pair(e.status, mapper.nullNode())
        }
    }

    private fun path() = "/api/portal/event/${event.id}"

    private fun assign(selection: String?, layoutId: Long? = layout.id) =
        execute(HttpRequest.PUT("${path()}/venue", mapOf("venueId" to venue.id, "layoutId" to layoutId, "groupId" to group.id, "seatSelection" to selection)), "place-owner").first

    private fun hold(vararg labels: String, token: String? = null, standing: Int = 0, user: String = "place-guest") =
        execute(HttpRequest.POST("${path()}/place/hold", mapOf("token" to token, "seatIds" to labels.map { seats.getValue(it) }, "standing" to if (standing > 0) listOf(mapOf("blockId" to this.standing, "amount" to standing)) else emptyList())), user)

    private fun token(vararg labels: String, standing: Int = 0, user: String = "place-guest") = hold(*labels, standing = standing, user = user).second["hold"]["token"].asText()

    private fun info() = execute(HttpRequest.GET<Any>("${path()}/place"), "place-guest").second

    private fun occupied() = info()["occupied"].map { node -> seats.entries.single { it.value == node["seatId"].asLong() }.key }.sorted()

    private fun freeStanding() = info()["standing"].single()["free"].asInt()

    private fun book(size: Long, token: String?, account: Account = guest, names: List<String> = emptyList()) =
        registrationService.addParticipant(account, registration.id, account, ParticipateRequest(size, "", true, names, token))

    private fun places(): Map<String, String?> {
        val places = placeRepository.findByEventId(event.id).associateBy { it.ticketId }
        return ticketService.get(registration).filter { it.status == TicketStatus.VALID }.associate { ticket ->
            val place = places[ticket.id]
            ticket.code.takeLast(1) to place?.let { p -> seats.entries.find { it.value == p.seatId }?.key ?: "Hinten" }
        }
    }

    @Test
    fun placesAreHeldForFiveMinutes() {
        assertEquals(HttpStatus.OK, assign("OPTIONAL"))
        val (status, result) = hold("A1", "A2", standing = 1)
        assertEquals(HttpStatus.OK, status)
        val token = result["hold"]["token"].asText()
        assertEquals(listOf("A1", "A2"), occupied())
        assertEquals(300, result["hold"]["secondsLeft"].asLong())
        assertEquals(1, freeStanding())
        assertEquals("OPTIONAL", info()["seatSelection"].asText())

        val conflict = hold("A2", "B1", standing = 2, user = "place-other").second
        assertTrue(conflict["hold"].isNull)
        assertEquals(listOf(seats["A2"]), conflict["unavailableSeatIds"].map { it.asLong() })
        assertEquals(listOf(standing), conflict["unavailableBlockIds"].map { it.asLong() })
        assertEquals(listOf("A1", "A2"), occupied())

        every { provider.now() } returns timestamp.plusMinutes(4)
        val changed = hold("A2", "B1", token = token).second["hold"]
        assertEquals(token, changed["token"].asText())
        assertEquals(result["hold"]["expires"], changed["expires"])
        assertEquals(60, changed["secondsLeft"].asLong())
        assertEquals(listOf("A2", "B1"), occupied())
        assertEquals(2, freeStanding())

        every { provider.now() } returns timestamp.plusMinutes(5)
        assertTrue(occupied().isEmpty())
        assertNotEquals(token, hold("B1", token = token).second["hold"]["token"].asText())
        assertThrows(InvalidRequestException::class.java) { book(2, token) }
    }

    @Test
    fun heldPlacesAreReleased() {
        assign("OPTIONAL")
        val token = token("A1")
        assertEquals(HttpStatus.OK, execute(HttpRequest.DELETE<Any>("${path()}/place/hold/$token"), "place-guest").first)
        assertTrue(occupied().isEmpty())
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.DELETE<Any>("${path()}/place/hold/$token"), "place-guest").first)
    }

    @Test
    fun invalidSelectionsAreRejected() {
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>("${path()}/place"), "place-guest").first)
        assertEquals(HttpStatus.BAD_REQUEST, hold("A1").first)
        assign("OPTIONAL")
        assertEquals(HttpStatus.BAD_REQUEST, hold().first)
        assertEquals(HttpStatus.BAD_REQUEST, hold("A1", "A1").first)
        assertEquals(HttpStatus.BAD_REQUEST, hold("C2").first)
        assertEquals(HttpStatus.BAD_REQUEST, hold(standing = 11).first)
        assertEquals(HttpStatus.UNAUTHORIZED, execute(HttpRequest.GET<Any>("${path()}/place"), null).first)
        moduleService.setEnabled("site", false)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>("${path()}/place"), "place-guest").first)
    }

    @Test
    fun chosenPlacesBelongToTheTickets() {
        assign("REQUIRED")
        assertThrows(InvalidRequestException::class.java) { book(2, null) }
        assertThrows(InvalidRequestException::class.java) { book(2, token("A1")) }
        assertThrows(InvalidRequestException::class.java) { book(1, token("B1", "B2")) }
        assertThrows(InvalidRequestException::class.java) { book(1, "unbekannt") }
        assertTrue(registrationService.getParticipants(registration.id).isEmpty())
        every { provider.now() } returns timestamp.plusMinutes(6)

        val token = token("B2", "A1", standing = 1)
        book(3, token)
        assertEquals(mapOf("1" to "B2", "2" to "A1", "3" to "Hinten"), places())
        assertEquals(1, freeStanding())
        every { provider.now() } returns timestamp.plusMinutes(20)
        assertEquals(listOf("A1", "B2"), occupied())
        assertEquals(listOf(seats["A1"]), hold("A1", user = "place-other").second["unavailableSeatIds"].map { it.asLong() })

        registrationService.returnTicket(guest, registration.id, ticketService.get(registration)[1].id)
        assertEquals(listOf("B2"), occupied())
        registrationService.removeParticipant(guest, registration.id, guest)
        assertTrue(occupied().isEmpty())
        assertEquals(2, freeStanding())
    }

    @Test
    fun optionalPlacesCanBeLeftOut() {
        assign("OPTIONAL")
        book(2, null)
        assertEquals(mapOf("1" to null, "2" to null), places())
        book(2, token("A1", user = "place-other"), other)
        assertEquals(mapOf("1" to null, "2" to null, "3" to "A1", "4" to null), places())
    }

    @Test
    fun requiredPlacesAreAssignedAutomatically() {
        book(1, null)
        assertEquals(HttpStatus.OK, assign("REQUIRED"))
        assertEquals(mapOf("1" to "A1"), places())

        registrationService.addParticipant(owner, registration.id, other, ParticipateRequest(3, ""))
        assertEquals(listOf("B1", "B2", "B3"), places().values.drop(1))
        registrationService.addParticipant(owner, registration.id, owner, ParticipateRequest(4, "", true, seatHoldToken = token("A2", "C1", standing = 2)))
        assertEquals(setOf("A1", "A2", "B1", "B2", "B3", "C1", "Hinten"), places().values.toSet())
        assertEquals(8, places().size)
    }

    @Test
    fun waitingGuestsGetAFreePlace() {
        assign("REQUIRED")
        registrationService.addParticipant(owner, registration.id, other, ParticipateRequest(8, ""))
        assertEquals(8, places().values.filterNotNull().size)
        assertTrue(book(2, null)!!.participant!!.waitingList)
        registrationService.removeParticipant(owner, registration.id, other)
        assertEquals(listOf("A1", "A2"), places().values.toList())
    }

    @Test
    fun placesAreNeverBookedTwice() {
        assign("REQUIRED")
        val executor = Executors.newFixedThreadPool(8)
        try {
            val held = executor.invokeAll(List(8) { Callable { hold("A1", standing = 1, user = if (it % 2 == 0) "place-guest" else "place-other").second["hold"].isNull } }).map { it.get() }
            assertEquals(1, held.count { !it })
        } finally {
            executor.shutdownNow()
        }
        assertEquals(listOf("A1"), occupied())
        assertEquals(1, freeStanding())
    }

    @Test
    fun seatSelectionNeedsTicketsAndPlaces() {
        assertEquals(HttpStatus.BAD_REQUEST, assign("OPTIONAL", null))
        val request = EventTestData.createRequest(start = event.start, finish = event.finish)
        eventService.update(owner, event.id, request.copy(registration = RegistrationTestData.updateRequest(9)))
        assertEquals(HttpStatus.BAD_REQUEST, assign("REQUIRED"))
        assertEquals(HttpStatus.OK, assign("OPTIONAL"))
        assertEquals(HttpStatus.OK, assign(null))
        val info = execute(HttpRequest.GET<Any>("${path()}/venue"), "place-guest").second
        assertEquals("OPTIONAL", info["seatSelection"].asText())
        assertEquals(listOf(6, 2), listOf(info["capacity"]["seats"].asInt(), info["capacity"]["standing"].asInt()))
        val option = execute(HttpRequest.GET<Any>("/api/portal/venue"), "place-owner").second.single { it["venue"]["id"].asLong() == venue.id }
        assertEquals(listOf(info["capacity"]), option["capacities"].toList())
        eventService.update(owner, event.id, request.copy(registration = RegistrationTestData.updateRequest(8, ticketsEnabled = false)))
        assertEquals(HttpStatus.BAD_REQUEST, assign("OPTIONAL"))
    }

    @Test
    fun bookedLayoutsAreLocked() {
        assign("REQUIRED")
        val copy = layoutService.copy(owner, venue, layout, VenueLayoutCopyRequest("Kopie"))
        val token = token("A1")
        assertEquals("Reihen 2", layoutGuard.update(admin, site.id, room.id, layout.id, request("Reihen 2"))?.layout?.name)
        book(1, token)

        assertThrows(InvalidRequestException::class.java) { layoutGuard.update(admin, site.id, room.id, layout.id, request("Reihen 3")) }
        assertThrows(InvalidRequestException::class.java) { layoutGuard.delete(admin, site.id, room.id, layout.id) }
        assertThrows(InvalidRequestException::class.java) { siteGuard.deleteVenue(admin, site.id, room.id) }
        assertThrows(InvalidRequestException::class.java) { siteGuard.deleteRoom(admin, site.id, room.id) }
        assertThrows(InvalidRequestException::class.java) { siteGuard.delete(admin, site.id) }
        assertEquals(HttpStatus.BAD_REQUEST, assign("REQUIRED", copy.id))
        assertEquals(HttpStatus.BAD_REQUEST, assign("OFF"))
        assertEquals(HttpStatus.BAD_REQUEST, execute(HttpRequest.DELETE<Any>("${path()}/venue"), "place-owner").first)
        assertEquals(HttpStatus.OK, assign("OPTIONAL"))
        assertTrue(execute(HttpRequest.GET<Any>("${path()}/venue"), "place-guest").second["placesBooked"].asBoolean())

        registrationService.removeParticipant(guest, registration.id, guest)
        assertEquals(HttpStatus.OK, assign("REQUIRED", copy.id))
        assertNotNull(layoutGuard.delete(admin, site.id, room.id, layout.id))
    }

    private fun external(method: HttpMethod, share: String, path: String, body: Any? = null) =
        execute(HttpRequest.create<Any>(method, "/api/external/event/$share/$path").apply { body?.let { body(it) } }, null)

    private fun externalHold(share: String, vararg labels: String): String =
        external(HttpMethod.POST, share, "place/hold", mapOf("token" to null, "seatIds" to labels.map { seats.getValue(it) }, "standing" to emptyList<Any>())).second["hold"]["token"].asText()

    private fun externalBook(share: String, name: String, size: Long, token: String?) =
        external(HttpMethod.POST, share, "participant", ExternalParticipantAddRequest("Paula", "Gast", "$name@place.local", "", "", size, true, listOf("Paula Gast"), token)).first

    private fun externalConfirm(share: String, name: String): String {
        val data = externalRepository.findByEventIdAndEmail(event.id, "$name@place.local")!!
        return external(HttpMethod.POST, share, "participant/${data.id}/confirm", ExternalParticipantConfirmRequest(data.code)).second["status"].asText()
    }

    private fun ticketPlaces(path: String, user: String): List<Pair<String, String>?> =
        execute(HttpRequest.GET<Any>("/api/portal/registration/${registration.id}/ticket$path"), user).second
            .map { ticket -> ticket["place"]?.takeUnless { it.isNull }?.let { it["type"].asText() to it["label"].asText() } }

    @Test
    fun ticketsNameTheirPlaces() {
        assign("OPTIONAL")
        book(4, token("A1", "C1", standing = 1))
        val expected = listOf("SEAT" to "Mitte A1", "WHEELCHAIR" to "Mitte C1", "STANDING" to "Hinten", "FREE" to "")
        assertEquals(expected, ticketPlaces("/own", "place-guest"))
        assertEquals(expected, ticketPlaces("", "place-owner"))

        val ticket = ticketService.getOwn(registration, guest).first()
        val checkIn = execute(HttpRequest.POST("/api/portal/registration/${registration.id}/ticket/check-in", mapOf("code" to ticket.code)), "place-owner").second
        assertEquals("Mitte A1", checkIn["ticket"]["place"]["label"].asText())
        val reverted = execute(HttpRequest.DELETE<Any>("/api/portal/registration/${registration.id}/ticket/${ticket.id}/check-in"), "place-owner").second
        assertEquals("Mitte A1", reverted["place"]["label"].asText())

        val pdf = pdfService.create(registration, ticketService.getOwn(registration, guest), null)!!
        val text = Loader.loadPDF(pdf).use { PDFTextStripper().getText(it) }
        listOf("Mitte A1", "Mitte C1 (Rollstuhl)", "Stehplatz, Hinten", "Freie Platzwahl").forEach { assertTrue(text.contains(it), it) }

        registrationService.removeParticipant(guest, registration.id, guest)
        assertEquals(List(4) { null }, ticketPlaces("", "place-owner"))
        assign("OFF")
        book(1, null)
        assertNull(ticketPlaces("/own", "place-guest").last())
    }

    private fun reservationPath(id: Long? = null, action: String = "") = "${path()}/reservation${id?.let { "/$it" }.orEmpty()}$action"

    private fun reserve(name: String, amount: Int, user: String = "place-owner") =
        execute(HttpRequest.POST(reservationPath(), mapOf("name" to name, "amount" to amount)), user)

    private fun setPlaces(id: Long, vararg labels: String, standing: Int = 0) =
        execute(
            HttpRequest.PUT(
                reservationPath(id, "/place"),
                mapOf("seatIds" to labels.map { seats.getValue(it) }, "standing" to if (standing > 0) listOf(mapOf("blockId" to this.standing, "amount" to standing)) else emptyList())
            ), "place-owner"
        )

    private fun labels(reservation: JsonNode) = reservation["places"].map { place -> seats.entries.find { it.value == place["seatId"].asLong() }?.key ?: "Hinten" }

    private fun reservations() = execute(HttpRequest.GET<Any>(reservationPath()), "place-owner").second.associate { it["name"].asText() to labels(it) }

    private fun freePlaces() = registrationService.findInfoByEvent(event)!!.getFreePlaces()

    @Test
    fun placesAreReservedForGroups() {
        assign("OPTIONAL")
        val (status, choir) = reserve(" Chor ", 4)
        assertEquals(HttpStatus.OK, status)
        assertEquals("Chor", choir["name"].asText())
        val choirId = choir["id"].asLong()
        val teamId = reserve("Team", 1).second["id"].asLong()

        assertEquals(listOf("B1", "B2", "Hinten"), labels(setPlaces(choirId, "B1", "B2", standing = 1).second["reservation"]))
        assertEquals(5, freePlaces())
        assertEquals(1, freeStanding())
        assertEquals(setOf("RESERVED"), info()["occupied"].map { it["state"].asText() }.toSet())
        assertTrue(hold("B1").second["hold"].isNull)

        setPlaces(teamId, "B1")
        assertEquals(mapOf("Chor" to listOf("B2", "Hinten"), "Team" to listOf("B1")), reservations())
        assertEquals(5, freePlaces())
        assertEquals(HttpStatus.BAD_REQUEST, assign("OFF"))

        val token = token("A1", standing = 1)
        val conflict = setPlaces(choirId, "A1", "B2", standing = 2).second
        assertEquals(listOf(seats["A1"]), conflict["unavailableSeatIds"].map { it.asLong() })
        assertEquals(listOf(standing), conflict["unavailableBlockIds"].map { it.asLong() })
        assertEquals(listOf("B2", "Hinten"), labels(conflict["reservation"]))
        placeService.release(event, token)

        val changed = execute(HttpRequest.PUT(reservationPath(choirId), mapOf("name" to "Jugendchor", "amount" to 6)), "place-owner").second
        assertEquals(6, changed["amount"].asInt())
        assertEquals(listOf("B2", "Hinten"), labels(changed))
        assertEquals(HttpStatus.OK, execute(HttpRequest.DELETE<Any>(reservationPath(choirId)), "place-owner").first)
        assertTrue(setPlaces(teamId).second["reservation"]["places"].isEmpty)
        assertTrue(occupied().isEmpty())
        assertEquals(8, freePlaces())
        assertEquals(HttpStatus.OK, assign("OFF"))
    }

    @Test
    fun reservationsAreFilledAutomatically() {
        assign("OPTIONAL")
        val pair = reserve("Paar", 1).second["id"].asLong()
        val three = reserve("Drei", 3).second["id"].asLong()
        val many = reserve("Viele", 9).second["id"].asLong()
        val fill = { id: Long -> execute(HttpRequest.POST(reservationPath(id, "/fill"), ""), "place-owner") }
        assertEquals(listOf("B1", "B2", "B3"), labels(fill(three).second))
        assertEquals(listOf("B1", "B2", "B3"), labels(fill(three).second))
        setPlaces(three)
        setPlaces(pair, "B2")
        assertEquals(listOf("A1", "A2", "B1", "B3"), labels(fill(many).second))
        assertEquals(listOf("B2"), labels(fill(pair).second))
        assertEquals(HttpStatus.NOT_FOUND, fill(0).first)
    }

    @Test
    fun reservationsNeedFreePlaces() {
        assign("OPTIONAL")
        val id = reserve("Chor", 3).second["id"].asLong()
        book(6, null)
        assertEquals(HttpStatus.BAD_REQUEST, setPlaces(id, "B1", "B2", "B3").first)
        assertEquals(HttpStatus.BAD_REQUEST, execute(HttpRequest.POST(reservationPath(id, "/fill"), ""), "place-owner").first)
        assertEquals(HttpStatus.OK, setPlaces(id, "B1", "B2").first)

        book(2, null, other)
        assertTrue(registrationService.getParticipants(registration.id).single { it.author.id == other.id }.waitingList)
        assertEquals(HttpStatus.OK, setPlaces(id, "B1").first)
        assertTrue(registrationService.getParticipants(registration.id).single { it.author.id == other.id }.waitingList)
        assertEquals(HttpStatus.OK, execute(HttpRequest.DELETE<Any>(reservationPath(id)), "place-owner").first)
        assertFalse(registrationService.getParticipants(registration.id).single { it.author.id == other.id }.waitingList)
    }

    private fun issue(id: Long, email: String = "place-choir@test.de", firstName: String = "Kim") =
        execute(HttpRequest.POST(reservationPath(id, "/ticket"), mapOf("firstName" to firstName, "lastName" to "Muster", "email" to email)), "place-owner").first

    @Test
    fun ticketsAreIssuedForReservations() {
        assign("OPTIONAL")
        val id = reserve("Chor", 4).second["id"].asLong()
        assertEquals(HttpStatus.BAD_REQUEST, issue(id))
        setPlaces(id, "B1", "B2", standing = 1)
        assertEquals(HttpStatus.BAD_REQUEST, issue(id, "kein-mail"))
        assertEquals(HttpStatus.BAD_REQUEST, issue(id, firstName = " "))
        assertEquals(HttpStatus.NOT_FOUND, issue(id + 1000))
        book(5, null)
        book(1, null, other)

        assertEquals(HttpStatus.OK, issue(id))
        val contact = registrationService.getParticipants(registration.id).single { it.author.id !in setOf(guest.id, other.id) }
        assertEquals(3, contact.size)
        assertFalse(contact.waitingList)
        val tickets = ticketService.getValid(registration, contact.id)
        assertEquals(listOf("Mitte B1", "Mitte B2", "Hinten"), tickets.map { it.place?.label })
        assertEquals(setOf("Chor"), tickets.map { it.name }.toSet())
        assertTrue(registrationService.getParticipants(registration.id).single { it.author.id == other.id }.waitingList)
        assertEquals(mapOf("Chor" to emptyList<String>()), reservations())
        assertEquals(setOf("TAKEN"), info()["occupied"].map { it["state"].asText() }.toSet())

        registrationService.removeParticipant(guest, registration.id, guest)
        val second = reserve("Band", 1).second["id"].asLong()
        setPlaces(second, "A1")
        assertEquals(HttpStatus.OK, issue(second, firstName = "Anders"))
        val changed = registrationService.getParticipants(registration.id).single { it.id == contact.id }
        assertEquals(4, changed.size)
        assertEquals(contact.author.name, changed.author.name)
        assertEquals(listOf("Chor", "Chor", "Chor", "Band"), ticketService.getValid(registration, contact.id).map { it.name })
        assertEquals("Mitte A1", ticketService.getValid(registration, contact.id).last().place?.label)
        assertEquals(setOf("Chor"), reservations().keys)
    }

    @Test
    fun failedIssuesKeepThePlaces() {
        assign("OPTIONAL")
        book(2, null)
        registrationService.addParticipant(owner, registration.id, ParticipantAddRequest("Toni", "Wartend", "place-waiting@test.de", "", "", 8, ""))
        val id = reserve("Chor", 1).second["id"].asLong()
        assertEquals(HttpStatus.OK, setPlaces(id, "B1").first)
        assertEquals(HttpStatus.BAD_REQUEST, issue(id, "place-waiting@test.de"))
        assertEquals(mapOf("Chor" to listOf("B1")), reservations())
        every { provider.now() } returns timestamp.plusMinutes(10)
        assertEquals(mapOf("Chor" to listOf("B1")), reservations())
        assertEquals(listOf("B1"), occupied())
    }

    @Test
    fun requiredPlacesSkipReservations() {
        assign("REQUIRED")
        val id = reserve("Chor", 2).second["id"].asLong()
        setPlaces(id, "A1", "A2")
        registrationService.addParticipant(owner, registration.id, guest, ParticipateRequest(3, ""))
        assertEquals(listOf("B1", "B2", "B3"), places().values.toList())
    }

    @Test
    fun onlyOrganizersReservePlaces() {
        assertEquals(HttpStatus.NOT_FOUND, reserve("Chor", 2).first)
        assign("OPTIONAL")
        assertEquals(HttpStatus.FORBIDDEN, reserve("Chor", 2, "place-guest").first)
        assertEquals(HttpStatus.FORBIDDEN, execute(HttpRequest.GET<Any>(reservationPath()), "place-guest").first)
        assertEquals(HttpStatus.BAD_REQUEST, reserve(" ", 2).first)
        assertEquals(HttpStatus.BAD_REQUEST, reserve("Chor", -1).first)
        val id = reserve("Chor", 2).second["id"].asLong()
        assertEquals(HttpStatus.BAD_REQUEST, setPlaces(id, "C2").first)
        assertEquals(HttpStatus.BAD_REQUEST, setPlaces(id, "A1", "A1").first)
        assertEquals(HttpStatus.NOT_FOUND, setPlaces(id + 1000, "A1").first)
        moduleService.setEnabled("site", false)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>(reservationPath()), "place-owner").first)
    }

    @Test
    fun guestsWithoutAccountKeepTheirPlacesUntilTheyConfirm() {
        val share = shareService.setEnabled(owner, event, PatchRequest(true))!!.id
        assertEquals(HttpStatus.NOT_FOUND, external(HttpMethod.GET, share, "place").first)
        assign("REQUIRED")
        assertEquals("REQUIRED", external(HttpMethod.GET, share, "place").second["seatSelection"].asText())
        assertEquals(HttpStatus.NOT_FOUND, external(HttpMethod.GET, "unknown", "place").first)
        assertEquals(HttpStatus.BAD_REQUEST, externalBook(share, "none", 1, null))
        assertEquals(HttpStatus.BAD_REQUEST, externalBook(share, "none", 1, "unknown"))

        val token = externalHold(share, "A1", "A2")
        assertEquals(HttpStatus.BAD_REQUEST, externalBook(share, "paula", 1, token))
        assertEquals(HttpStatus.OK, externalBook(share, "paula", 2, token))
        assertEquals(HttpStatus.OK, externalBook(share, "paula", 2, token))
        assertEquals(HttpStatus.OK, externalBook(share, "paula", 1, externalHold(share, "B1")))
        assertEquals(listOf("A1", "A2"), occupied())

        every { provider.now() } returns timestamp.plusMinutes(29)
        assertEquals(listOf("A1", "A2"), occupied())
        assertEquals(HttpStatus.OK, externalBook(share, "paula", 2, externalHold(share, "B1", "B2")))
        assertEquals(listOf("B1", "B2"), occupied())
        every { provider.now() } returns timestamp.plusMinutes(58)
        assertEquals("ACCEPTED", externalConfirm(share, "paula"))
        assertEquals(listOf("B1", "B2"), places().values.filterNotNull().sorted())

        assertEquals(HttpStatus.OK, externalBook(share, "late", 1, externalHold(share, "A1")))
        every { provider.now() } returns timestamp.plusMinutes(89)
        assertEquals(listOf("B1", "B2"), occupied())
    }

    @Test
    fun guestsWithoutAccountReleaseTheirPlaces() {
        val share = shareService.setEnabled(owner, event, PatchRequest(true))!!.id
        assign("REQUIRED")
        val token = externalHold(share, "A1")
        assertEquals(HttpStatus.OK, external(HttpMethod.DELETE, share, "place/hold/$token").first)
        assertEquals(emptyList<String>(), occupied())

        assertEquals(HttpStatus.OK, externalBook(share, "cleared", 1, externalHold(share, "A2")))
        placeService.clearHolds(event)
        assertEquals("ACCEPTED", externalConfirm(share, "cleared"))
        assertEquals(1, places().values.filterNotNull().size)

        shareService.setEnabled(owner, event, PatchRequest(false))
        assertEquals(HttpStatus.NOT_FOUND, external(HttpMethod.GET, share, "place").first)
    }

    private fun request(name: String): VenueLayoutChangeRequest {
        val blocks = layoutService.getPlan(layout).blocks.map { block ->
            VenueLayoutBlockChangeRequest(block.id, block.type, block.name, block.capacity, block.accessible, block.posX, block.posY, block.rotation, block.seats.map { VenueLayoutSeatChangeRequest(it.id, it.rowLabel, it.seatNumber, it.type, it.posX, it.posY) }, block.width, block.height)
        }
        return layoutRequest.copy(name = name, blocks = blocks)
    }
}
