package de.sambalmueslie.openevent.gateway.portal

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.VenueAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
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
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.backoffice.site.VenueLayoutGuardService
import de.sambalmueslie.openevent.gateway.backoffice.venue.EventVenueGuardService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.AddressTestData
import de.sambalmueslie.openevent.testdata.EventTestData
import de.sambalmueslie.openevent.testdata.ParticipantTestData
import de.sambalmueslie.openevent.testdata.RegistrationTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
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
import io.mockk.every
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

private const val VENUE_USER_HEADER = "X-Test-Venue-User"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.event-venue-controller", value = "true")
class EventVenueControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.event-venue-controller")
    class EventVenueAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val user = request.headers[VENUE_USER_HEADER] ?: return Mono.empty()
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
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var accessService: VenueAccessService

    @Inject
    lateinit var roomAccessService: RoomAccessService

    @Inject
    lateinit var bookingService: RoomBookingCrudService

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
    lateinit var timeProvider: TimeProvider

    @Inject
    lateinit var moduleService: ModuleService

    @Inject
    lateinit var siteGuard: SiteGuardService

    @Inject
    lateinit var layoutGuard: VenueLayoutGuardService

    @Inject
    lateinit var backofficeGuard: EventVenueGuardService

    private val mapper = ObjectMapper()

    private lateinit var owner: Account
    private lateinit var accessLeader: Account
    private lateinit var site: Site
    private lateinit var room: Room
    private lateinit var venue: Venue
    private lateinit var layout: VenueLayout
    private lateinit var group: Group
    private lateinit var event: Event
    private lateinit var eventRequest: EventChangeRequest

    @BeforeEach
    fun setup() {
        owner = createAccount("venue-owner")
        createAccount("venue-guest")
        site = SiteTestData.create(siteService, owner)
        room = createRoom("Saal")
        venue = venueService.create(owner, room, VenueChangeRequest("Kirchsaal", "", VenueStatus.ACTIVE))
        layout = layoutService.create(owner, venue, layoutRequest)
        val area = areaService.create(owner, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        accessLeader = createAccount("venue-leader")
        group = groupService.create(accessLeader, GroupChangeRequest(GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        memberService.create(accessLeader, group, owner, member)
        roomAccessService.assign(room, group)
        permissionSetService.assign(siteService.createPermissionSet(owner, site, PermissionSetChangeRequest("Buchung", "", setOf("room.book"))), owner)
        eventRequest = EventTestData.createRequest(start = timeProvider.now().plusDays(1), finish = timeProvider.now().plusDays(1).plusHours(2))
        event = eventService.create(owner, eventRequest)
    }

    @AfterEach
    fun cleanup() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
        eventService.delete(owner, event.id)
        siteService.delete(owner, site.id)
        groupService.delete(owner, group.id)
    }

    private val member = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null)

    private val layoutRequest = VenueLayoutChangeRequest("Reihen", "", null, null, null, null, emptyList())

    private fun createRoom(name: String, confirmationRequired: Boolean = false) = roomService.create(owner, site, RoomChangeRequest(name, "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, confirmationRequired))

    private fun createAccount(externalId: String) =
        accountStorage.findByExternalId(externalId) ?: accountStorage.create(AccountTestData.accountRequest(name = externalId, externalId = externalId))

    private fun <T : Any> execute(request: MutableHttpRequest<T>, user: String? = "venue-owner"): Pair<HttpStatus, JsonNode> {
        user?.let { request.header(VENUE_USER_HEADER, it) }
        return try {
            client.toBlocking().exchange<T, String>(request, String::class.java).let { Pair(it.status, mapper.readTree(it.body() ?: "null")) }
        } catch (e: HttpClientResponseException) {
            Pair(e.status, mapper.nullNode())
        }
    }

    private fun path(id: Long = event.id) = "/api/portal/event/$id/venue"

    private fun assign(venueId: Long, layoutId: Long?, user: String = "venue-owner", groupId: Long? = null) =
        execute(HttpRequest.PUT(path(), """{"venueId":$venueId,"layoutId":$layoutId,"groupId":$groupId}"""), user)

    private fun options(user: String = "venue-owner") =
        execute(HttpRequest.GET<Any>("/api/portal/venue"), user).second.filter { it["site"]["id"].asLong() == site.id }.map { it["venue"]["id"].asLong() }

    private fun street() = eventService.getLocation(event.id)?.street

    @Test
    fun venueIsAssignedAndRemoved() {
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>(path())).first)

        val (status, body) = assign(venue.id, layout.id)
        assertEquals(HttpStatus.OK, status)
        assertEquals(listOf(venue.id, room.id, site.id, layout.id), listOf("venue", "room", "site", "layout").map { body[it]["id"].asLong() })
        val shown = execute(HttpRequest.GET<Any>(path()), "venue-guest").second
        assertTrue(shown["booking"].isNull)
        assertEquals(venue.id, shown["venue"]["id"].asLong())
        assertEquals(street(), body["address"]["street"].asText())
        assertEquals(siteService.getAddress(site)?.street, street())

        assertTrue(assign(venue.id, null).second["layout"].isNull)
        assertEquals(HttpStatus.FORBIDDEN, assign(venue.id, null, "venue-guest").first)
        assertEquals(HttpStatus.FORBIDDEN, execute(HttpRequest.DELETE<Any>(path()), "venue-guest").first)

        assertEquals(HttpStatus.OK, execute(HttpRequest.DELETE<Any>(path())).first)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>(path())).first)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.DELETE<Any>(path())).first)
        assertEquals(siteService.getAddress(site)?.street, street())
    }

    @Test
    fun onlyAvailableVenuesCanBeSelected() {
        val foreign = venueService.create(owner, createRoom("Foyer"), VenueChangeRequest("Foyer", "", VenueStatus.ACTIVE))
        roomAccessService.assign(roomService.get(foreign.roomId)!!, group)
        val foreignLayout = layoutService.create(owner, foreign, layoutRequest)
        assertEquals(setOf(venue.id, foreign.id), options().toSet())
        assertEquals(HttpStatus.BAD_REQUEST, assign(-1, null).first)
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, foreignLayout.id).first)

        val youth = createGroup("Jugend")
        accessService.assign(venue, youth)
        assertEquals(listOf(foreign.id), options())
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null).first)
        accessService.assign(venue, group)
        assertEquals(setOf(venue.id, foreign.id), options().toSet())
        assertEquals(emptyList<Long>(), options("venue-guest"))
        assertEquals(HttpStatus.OK, assign(venue.id, null).first)
        groupService.delete(owner, youth.id)

        venueService.update(owner, venue.id, VenueChangeRequest("Kirchsaal", "", VenueStatus.ARCHIVED))
        assertEquals(listOf(foreign.id), options())
        assertEquals(HttpStatus.OK, assign(venue.id, layout.id).first)
        roomService.update(owner, foreign.roomId, RoomChangeRequest("Foyer", "", 0, 200, RoomType.OTHER, RoomStatus.ARCHIVED, true))
        assertEquals(emptyList<Long>(), options())
        assertEquals(HttpStatus.BAD_REQUEST, assign(foreign.id, null).first)
    }

    @Test
    fun helpersOfTheSiteScanTickets() {
        val helper = createAccount("venue-helper")
        eventService.update(owner, event.id, eventRequest.copy(registration = RegistrationTestData.updateRequest(4)))
        val registration = registrationService.findByEvent(event)!!
        registrationService.addParticipant(accessLeader, registration.id, accessLeader, ParticipantTestData.participateRequest(1))
        val tickets = "/api/portal/registration/${registration.id}/ticket"
        fun scan(code: String) = execute(HttpRequest.POST("$tickets/check-in", mapOf("code" to code)), "venue-helper")
        fun canScan(user: String) = execute(HttpRequest.GET<Any>("/api/portal/event/${event.id}/info"), user).second["canScanTickets"].asBoolean()

        val scanners = siteService.createPermissionSet(owner, site, PermissionSetChangeRequest("Einlass", "", setOf("ticket.scan")))
        assertEquals(HttpStatus.FORBIDDEN, scan("1").first)
        permissionSetService.assign(scanners, helper)
        assertEquals(listOf(true, true, false), listOf(canScan("venue-owner"), canScan("venue-helper"), canScan("venue-guest")))
        assertEquals("UNKNOWN", scan("99").second["status"].asText())

        assertEquals(HttpStatus.OK, assign(venue.id, null).first)
        assertEquals(listOf(true, false), listOf(canScan("venue-helper"), canScan("venue-guest")))
        val (status, result) = scan("1")
        assertEquals(HttpStatus.OK, status)
        assertEquals("CHECKED_IN", result["status"].asText())
        assertEquals(1, execute(HttpRequest.GET<Any>("$tickets/check-in"), "venue-helper").second["checkedIn"].asInt())
        val listed = execute(HttpRequest.GET<Any>(tickets), "venue-helper").second
        assertEquals(listOf(""), listed.map { it["token"].asText() })
        val ticketId = listed[0]["id"].asLong()
        assertEquals(HttpStatus.OK, execute(HttpRequest.DELETE<Any>("$tickets/$ticketId/check-in"), "venue-helper").first)
        assertEquals(HttpStatus.FORBIDDEN, execute(HttpRequest.PUT("$tickets/settings", mapOf("waitingList" to false, "cancelMinutes" to 0)), "venue-helper").first)
        assertEquals(HttpStatus.FORBIDDEN, execute(HttpRequest.DELETE<Any>("$tickets/$ticketId"), "venue-helper").first)
        assertEquals(HttpStatus.FORBIDDEN, execute(HttpRequest.GET<Any>(tickets), "venue-guest").first)

        moduleService.setEnabled("site", false)
        assertEquals(HttpStatus.FORBIDDEN, scan("1").first)
        moduleService.setEnabled("site", true)
        permissionSetService.revoke(scanners, helper)
        assertEquals(HttpStatus.FORBIDDEN, scan("1").first)

        val other = siteService.create(owner, SiteTestData.createRequest())
        permissionSetService.assign(siteService.createPermissionSet(owner, other, PermissionSetChangeRequest("Einlass", "", setOf("ticket.scan"))), helper)
        assertEquals(HttpStatus.FORBIDDEN, scan("1").first)
        execute(HttpRequest.DELETE<Any>(path()))
        assertEquals(HttpStatus.OK, scan("1").first)
    }

    @Test
    fun eventKeepsTheAddressOfTheSite() {
        assign(venue.id, layout.id)
        val updated = eventService.update(owner, event.id, eventRequest.copy(title = "Konzert", location = null))
        assertTrue(updated.hasLocation)
        assertEquals(siteService.getAddress(site)?.street, street())

        siteService.update(owner, site.id, SiteTestData.createRequest(address = AddressTestData.updateRequest()))
        assertEquals(AddressTestData.updateRequest().street, street())

        every { provider.now() } returns timestamp.plusDays(3)
        siteService.update(owner, site.id, SiteTestData.createRequest())
        assertEquals(AddressTestData.updateRequest().street, street())

        execute(HttpRequest.DELETE<Any>(path()))
        eventService.update(owner, event.id, eventRequest.copy(location = null))
        assertNull(street())
    }

    @Test
    fun deletedLayoutsAndVenuesLeaveTheEvent() {
        assign(venue.id, layout.id)
        layoutService.delete(owner, layout.id)
        val (status, body) = execute(HttpRequest.GET<Any>(path()))
        assertEquals(HttpStatus.OK, status)
        assertTrue(body["layout"].isNull)

        venueService.delete(owner, venue.id)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>(path())).first)
        assertEquals(event.id, eventService.get(event.id)?.id)
        assertNotNull(street())
    }

    private fun createGroup(title: String) =
        groupService.create(accessLeader, GroupChangeRequest(GroupType.TEAM, title, "", "", GroupStatus.ACTIVE, group.areaId, emptySet(), emptySet(), emptyMap()), emptyMap())

    private fun booking() = bookingService.get(execute(HttpRequest.GET<Any>(path())).second["booking"]["id"].asLong())!!

    private fun bookings() = bookingService.get(room, timestamp, timestamp.plusDays(30)).map { it.status }.sorted()

    @Test
    fun roomIsBookedWithTheVenue() {
        assertEquals(RoomBookingStatus.CONFIRMED.name, assign(venue.id, null).second["booking"]["status"].asText())
        val booking = booking()
        assertEquals(listOf(room.id, group.id, owner.id), listOf(booking.roomId, booking.groupId, booking.accountId))
        assertEquals(listOf(event.start, event.finish), listOf(booking.start, booking.finish))

        assertEquals(booking.id, assign(venue.id, layout.id).second["booking"]["id"].asLong())
        eventService.update(owner, event.id, eventRequest.copy(title = "Konzert"))
        assertEquals(booking.id, booking().id)

        val foreign = venueService.create(owner, createRoom("Foyer"), VenueChangeRequest("Foyer", "", VenueStatus.ACTIVE))
        assertEquals(HttpStatus.BAD_REQUEST, assign(foreign.id, null).first)
        assertEquals(booking.id, booking().id)
        roomAccessService.assign(roomService.get(foreign.roomId)!!, group)
        assertEquals(HttpStatus.OK, assign(foreign.id, null).first)
        assertEquals(foreign.roomId, booking().roomId)
        assertEquals(RoomBookingStatus.CANCELED, bookingService.get(booking.id)?.status)

        val current = booking()
        execute(HttpRequest.DELETE<Any>(path()))
        assertEquals(RoomBookingStatus.CANCELED, bookingService.get(current.id)?.status)
    }

    @Test
    fun groupMustBeClear() {
        val youth = createGroup("Jugend")
        memberService.create(accessLeader, youth, owner, member)
        roomAccessService.assign(room, youth)

        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null).first)
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null, groupId = -1).first)
        assertEquals(emptyList<RoomBookingStatus>(), bookings())
        assertEquals(HttpStatus.OK, assign(venue.id, null, groupId = youth.id).first)
        assertEquals(youth.id, booking().groupId)
        assertEquals(HttpStatus.OK, assign(venue.id, layout.id).first)
        assertEquals(youth.id, booking().groupId)
        assertEquals(HttpStatus.OK, assign(venue.id, layout.id, groupId = group.id).first)
        assertEquals(group.id, booking().groupId)
        assertEquals(listOf(RoomBookingStatus.CONFIRMED, RoomBookingStatus.CANCELED), bookings())

        groupService.delete(owner, group.id)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>(path())).first)
        assertNotNull(street())
        groupService.delete(owner, youth.id)
    }

    @Test
    fun bookingMovesWithTheEvent() {
        assign(venue.id, layout.id)
        val old = booking()
        val later = eventRequest.copy(title = "Konzert", start = event.start.plusHours(1), finish = event.finish.plusHours(1))
        eventService.update(createAccount("venue-guest"), event.id, later)
        val moved = booking()
        assertNotEquals(old.id, moved.id)
        assertEquals(listOf(later.start, later.finish, "Konzert", owner.id), listOf(moved.start, moved.finish, moved.title, moved.accountId))
        assertEquals(RoomBookingStatus.CANCELED, bookingService.get(old.id)?.status)

        val blocked = later.start.plusDays(1)
        bookingService.create(owner, room, group, RoomBookingChangeRequest("Chor", blocked, blocked.plusHours(1)))
        assertThrows(InvalidRequestException::class.java) { eventService.update(owner, event.id, later.copy(start = blocked, finish = blocked.plusHours(2))) }
        assertEquals(later.start, eventService.get(event.id)?.start)
        assertEquals(moved, booking())
        assertThrows(InvalidRequestException::class.java) { eventService.update(owner, event.id, later.copy(title = " ", start = later.start.plusHours(5), finish = later.finish.plusHours(5))) }
        assertEquals(moved, booking())
    }

    @Test
    fun setupAndTeardownAreBookedToo() {
        fun assign(setup: Int?, teardown: Int?) = execute(HttpRequest.PUT(path(), """{"venueId":${venue.id},"layoutId":null,"groupId":null,"setupMinutes":$setup,"teardownMinutes":$teardown}"""))
        fun available(from: Long, setup: Int) = execute(
            HttpRequest.GET<Any>("/api/portal/venue/${venue.id}/availability?start=${event.finish.plusMinutes(from)}&finish=${event.finish.plusHours(5)}&setupMinutes=$setup")
        ).second["available"].asBoolean()

        val info = assign(60, 30).second
        assertEquals(listOf(60, 30), listOf("setupMinutes", "teardownMinutes").map { info[it].asInt() })
        val booking = booking()
        assertEquals(listOf(event.start.minusHours(1), event.finish.plusMinutes(30)), listOf(booking.start, booking.finish))
        assertEquals(listOf(true, false, false), listOf(available(30, 0), available(0, 0), available(30, 15)))

        assertEquals(booking.id, assign(null, null).second["booking"]["id"].asLong())
        eventService.update(owner, event.id, eventRequest.copy(start = event.start.plusHours(1), finish = event.finish.plusHours(1)))
        assertEquals(listOf(event.start, event.finish.plusMinutes(90)), booking().let { listOf(it.start, it.finish) })
        assertEquals(HttpStatus.BAD_REQUEST, assign(-1, 0).first)
        assertEquals(HttpStatus.BAD_REQUEST, assign(0, 1441).first)
    }

    @Test
    fun eventWithVenueMovesToThePast() {
        roomService.update(owner, room.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        assign(venue.id, null)
        val past = eventRequest.copy(start = timestamp.minusDays(2), finish = timestamp.minusDays(2).plusHours(2))
        eventService.update(owner, event.id, past)
        assertEquals(past.start, eventService.get(event.id)?.start)
        assertEquals(listOf(past.start, past.finish, RoomBookingStatus.CONFIRMED), booking().let { listOf(it.start, it.finish, it.status) })

        execute(HttpRequest.DELETE<Any>(path()))
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null).first)
    }

    @Test
    fun runningEventsCanBeExtended() {
        assign(venue.id, null)
        every { provider.now() } returns event.start.plusMinutes(30)
        eventService.update(owner, event.id, eventRequest.copy(finish = event.finish.plusHours(1)))
        assertEquals(event.finish.plusHours(1), booking().finish)
        roomService.update(owner, room.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        assertThrows(InvalidRequestException::class.java) { eventService.update(owner, event.id, eventRequest.copy(finish = event.finish.plusHours(2))) }
        eventService.update(owner, event.id, eventRequest)
        assertEquals(RoomBookingStatus.CONFIRMED, booking().status)
    }

    @Test
    fun deletedVenuesReleaseTheRoom() {
        val admin = getAuthentication("venue-owner@test.de", "venue-owner", true, "site.admin")
        assertEquals(0, siteGuard.getVenueUsage(admin, site.id, room.id)?.events)
        assign(venue.id, layout.id)
        val booking = booking()
        assertEquals(1, siteGuard.getVenueUsage(admin, site.id, room.id)?.events)
        assertEquals(1, layoutGuard.getUsage(admin, site.id, room.id, layout.id)?.events)
        assertNull(siteGuard.getVenueUsage(admin, -1, room.id))

        siteGuard.deleteVenue(admin, site.id, room.id)
        assertEquals(RoomBookingStatus.CANCELED, bookingService.get(booking.id)?.status)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>(path())).first)
        assertNotNull(street())
    }

    @Test
    fun requestIsRenewedOnMove() {
        roomService.update(owner, room.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        assign(venue.id, null)
        assertEquals(RoomBookingStatus.REQUESTED, booking().status)
        permissionSetService.assign(siteService.createPermissionSet(owner, site, PermissionSetChangeRequest("Verwaltung", "", setOf("room.manage"))), accessLeader)
        bookingService.reject(accessLeader, booking(), "Putztag")
        assertEquals("Putztag", booking().reason)
        assertNotNull(eventService.get(event.id))

        eventService.update(owner, event.id, eventRequest.copy(start = event.start.plusDays(1), finish = event.finish.plusDays(1)))
        assertEquals(RoomBookingStatus.REQUESTED, booking().status)
        assertEquals(listOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.REJECTED), bookings())
    }

    @Test
    fun endedBookingIsRequestedAgain() {
        roomService.update(owner, room.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        permissionSetService.assign(siteService.createPermissionSet(owner, site, PermissionSetChangeRequest("Verwaltung", "", setOf("room.manage"))), accessLeader)
        assign(venue.id, layout.id)
        val endings = listOf<() -> Unit>(
            { bookingService.reject(accessLeader, booking(), "Putztag") },
            { bookingService.expire(accessLeader, booking()) },
            { bookingService.cancel(owner, booking()) },
        )
        endings.forEach { end ->
            end()
            val ended = booking()
            val (status, body) = assign(venue.id, layout.id, groupId = ended.groupId)
            assertEquals(HttpStatus.OK, status)
            assertEquals(layout.id, body["layout"]["id"].asLong())
            assertNotEquals(ended.id, booking().id)
            assertEquals(RoomBookingStatus.REQUESTED, booking().status)
            assertEquals(ended, bookingService.get(ended.id))
        }

        bookingService.cancel(owner, booking())
        val ended = booking()
        roomService.update(owner, room.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, false))
        val other = bookingService.create(owner, roomService.get(room.id)!!, group, RoomBookingChangeRequest("Chor", event.start.plusHours(1), event.finish))
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, layout.id).first)
        assertEquals(ended.id, booking().id)
        bookingService.cancel(owner, other)
        assertEquals(HttpStatus.OK, assign(venue.id, layout.id).first)
        assertEquals(RoomBookingStatus.CONFIRMED, booking().status)
    }

    @Test
    fun bookingEndsWithTheEvent() {
        assign(venue.id, null)
        eventService.cancel(owner, event.id, "krank")
        assertEquals(RoomBookingStatus.CANCELED, booking().status)
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null).first)

        val other = event
        event = eventService.create(owner, eventRequest)
        assign(venue.id, null)
        val booking = booking()
        assertEquals(RoomBookingStatus.CONFIRMED, booking.status)
        eventService.delete(owner, event.id)
        assertEquals(RoomBookingStatus.CANCELED, bookingService.get(booking.id)?.status)
        event = other
    }

    private fun book(title: String, start: Long, finish: Long) =
        bookingService.create(owner, roomService.get(room.id)!!, group, RoomBookingChangeRequest(title, event.start.plusHours(start), event.start.plusHours(finish)))

    private fun available(start: Long, finish: Long, eventId: Long? = null, user: String = "venue-owner"): Boolean? {
        val query = "start=${event.start.plusHours(start)}&finish=${event.start.plusHours(finish)}&groupId=${group.id}" + (eventId?.let { "&eventId=$it" } ?: "")
        return execute(HttpRequest.GET<Any>("/api/portal/venue/${venue.id}/availability?$query"), user).second["available"]?.asBoolean()
    }

    @Test
    fun existingBookingIsAdopted() {
        val own = book("Chor", -1, 5)
        assertEquals(true, available(0, 2))
        assertEquals(false, available(4, 6))
        assertNull(available(0, 2, user = "venue-guest"))
        val body = assign(venue.id, null).second
        assertEquals(own.id, body["booking"]["id"].asLong())
        assertTrue(body["bookingAdopted"].asBoolean())
        assertEquals(false, available(0, 2))
        assertEquals(true, available(0, 2, event.id))

        eventService.update(owner, event.id, eventRequest.copy(start = event.start.plusHours(2), finish = event.finish.plusHours(2)))
        assertEquals(own, booking())
        assertThrows(InvalidRequestException::class.java) { eventService.update(owner, event.id, eventRequest.copy(start = event.start.plusHours(4), finish = event.finish.plusHours(4))) }
        assertEquals(own, booking())

        eventService.update(owner, event.id, eventRequest.copy(start = event.start.plusHours(6), finish = event.finish.plusHours(6)))
        val moved = booking()
        assertNotEquals(own.id, moved.id)
        assertFalse(execute(HttpRequest.GET<Any>(path())).second["bookingAdopted"].asBoolean())
        assertEquals(RoomBookingStatus.CONFIRMED, bookingService.get(own.id)?.status)

        eventService.update(owner, event.id, eventRequest)
        assertEquals(own.id, booking().id)
        assertEquals(RoomBookingStatus.CANCELED, bookingService.get(moved.id)?.status)
    }

    @Test
    fun adoptedBookingOutlivesTheEvent() {
        val own = book("Chor", -1, 5)
        assign(venue.id, null)
        execute(HttpRequest.DELETE<Any>(path()))
        assertEquals(RoomBookingStatus.CONFIRMED, bookingService.get(own.id)?.status)

        assign(venue.id, null)
        val first = event
        event = eventService.create(owner, eventRequest)
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null).first)
        eventService.cancel(owner, first.id, "krank")
        assertEquals(RoomBookingStatus.CONFIRMED, bookingService.get(own.id)?.status)
        assertEquals(own.id, assign(venue.id, null).second["booking"]["id"].asLong())

        val later = eventService.create(owner, eventRequest.copy(start = event.finish, finish = event.finish.plusHours(1)))
        val body = execute(HttpRequest.PUT(path(later.id), """{"venueId":${venue.id},"layoutId":null,"groupId":${group.id}}""")).second
        assertEquals(own.id, body["booking"]["id"].asLong())
        eventService.delete(owner, later.id)
        eventService.delete(owner, first.id)
        assertEquals(RoomBookingStatus.CONFIRMED, bookingService.get(own.id)?.status)
    }

    @Test
    fun onlyMatchingBookingsAreAdopted() {
        val youth = createGroup("Jugend")
        memberService.create(accessLeader, youth, owner, member)
        roomAccessService.assign(room, youth)
        bookingService.create(owner, room, youth, RoomBookingChangeRequest("Jugend", event.start, event.finish))
        assertEquals(false, available(0, 2))
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null, groupId = group.id).first)
        assertEquals(HttpStatus.OK, assign(venue.id, null, groupId = youth.id).first)
        groupService.delete(owner, youth.id)

        memberService.create(owner, group, createAccount("venue-guest"), member)
        permissionSetService.assign(siteService.createPermissionSet(owner, site, PermissionSetChangeRequest("Gast", "", setOf("room.book"))), createAccount("venue-guest"))
        bookingService.create(createAccount("venue-guest"), room, group, RoomBookingChangeRequest("Fremd", event.start, event.finish))
        assertEquals(false, available(0, 2))
        assertEquals(HttpStatus.BAD_REQUEST, assign(venue.id, null).first)
    }

    @Test
    fun openRequestIsAdopted() {
        roomService.update(owner, room.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        val request = book("Chor", 0, 2)
        assertEquals(request.id, assign(venue.id, null).second["booking"]["id"].asLong())
        assertEquals(listOf(RoomBookingStatus.REQUESTED), bookings())
    }

    @Test
    fun sharedEventShowsOnlyTheNamesOfTheVenue() {
        val key = eventService.setShared(owner, event.id, PatchRequest(true))!!.share!!.share.id
        fun shared(path: String = "/venue") = execute(HttpRequest.GET<Any>("/api/external/event/$key$path"), null)

        eventService.setPublished(owner, event.id, PatchRequest(true))
        assertEquals(HttpStatus.NOT_FOUND, shared().first)
        assign(venue.id, layout.id)
        val (status, body) = shared()
        assertEquals(HttpStatus.OK, status)
        assertEquals(mapOf("name" to venue.name, "site" to site.name, "room" to room.name, "roomLabel" to room.label), mapper.convertValue(body, Map::class.java))
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>("/api/external/event/${event.id}/venue"), null).first)

        moduleService.setEnabled("site", false)
        assertEquals(HttpStatus.NOT_FOUND, shared().first)
        assertEquals(HttpStatus.OK, shared("").first)
        moduleService.setEnabled("site", true)

        eventService.setPublished(owner, event.id, PatchRequest(false))
        assertEquals(HttpStatus.NOT_FOUND, shared().first)
        eventService.setPublished(owner, event.id, PatchRequest(true))
        assertEquals(HttpStatus.OK, shared().first)
        eventService.setShared(owner, event.id, PatchRequest(false))
        assertEquals(HttpStatus.NOT_FOUND, shared().first)
    }

    @Test
    fun backofficeBooksForTheOwner() {
        createAccount("venue-admin")
        val admin = getAuthentication("venue-admin@test.de", "venue-admin", true, "event.admin")
        val writer = getAuthentication("venue-guest@test.de", "venue-guest", true, "event.read", "event.write")
        fun available(eventId: Long?) = backofficeGuard.getAvailability(admin, venue.id, owner.id, event.start, event.finish, group.id, eventId, null, null)?.available

        assertEquals(listOf(venue.id), backofficeGuard.getOptions(admin, owner.id)?.filter { it.site.id == site.id }?.map { it.venue.id })
        assertEquals(emptyList<Long>(), backofficeGuard.getOptions(admin, createAccount("venue-guest").id)?.filter { it.site.id == site.id }?.map { it.venue.id })
        assertNull(backofficeGuard.getOptions(admin, -1))
        assertNull(backofficeGuard.get(admin, event.id))
        assertEquals(true, available(null))

        val request = EventVenueChangeRequest(venue.id, layout.id, group.id)
        val info = backofficeGuard.assign(admin, event.id, request)!!
        assertEquals(listOf(owner.id, group.id, RoomBookingStatus.CONFIRMED), info.booking!!.let { listOf(it.accountId, it.groupId, it.status) })
        assertEquals(info, backofficeGuard.get(admin, event.id))
        assertEquals(booking(), info.booking)
        assertEquals(siteService.getAddress(site)?.street, street())
        assertEquals(false, available(null))
        assertEquals(true, available(event.id))

        assertThrows(InsufficientPermissionsException::class.java) { backofficeGuard.getOptions(writer, owner.id) }
        assertThrows(InsufficientPermissionsException::class.java) { backofficeGuard.get(writer, event.id) }
        assertThrows(InsufficientPermissionsException::class.java) { backofficeGuard.assign(writer, event.id, request) }
        assertThrows(InsufficientPermissionsException::class.java) { backofficeGuard.revoke(writer, event.id) }

        assertNotNull(backofficeGuard.revoke(admin, event.id))
        assertNull(backofficeGuard.get(admin, event.id))
        assertNull(backofficeGuard.assign(admin, -1, request))
        assertEquals(listOf(RoomBookingStatus.CANCELED), bookings())
    }

    @Test
    fun endpointsNeedTheModules() {
        moduleService.setEnabled("site", false)
        assertEquals(HttpStatus.NOT_FOUND, execute(HttpRequest.GET<Any>("/api/portal/venue")).first)
        assertEquals(HttpStatus.NOT_FOUND, assign(venue.id, null).first)
    }
}
