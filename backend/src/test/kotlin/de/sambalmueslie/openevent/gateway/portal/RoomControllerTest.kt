package de.sambalmueslie.openevent.gateway.portal

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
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
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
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
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.reactivestreams.Publisher
import reactor.core.publisher.Mono

private const val USER_HEADER = "X-Test-User"

@MicronautTest(transactional = false)
@Property(name = "micronaut.security.enabled", value = "true")
@Property(name = "micronaut.security.token.jwt.enabled", value = "false")
@Property(name = "test.room-controller", value = "true")
class RoomControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.room-controller")
    class RoomAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val user = request.headers[USER_HEADER] ?: return Mono.empty()
            return Mono.just(getAuthentication("$user@test.de", user, true))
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
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var accessService: RoomAccessService

    @Inject
    lateinit var bookingService: RoomBookingCrudService

    @Inject
    lateinit var moduleService: ModuleService

    @Inject
    lateinit var activityService: ActivityCrudService

    private val path = "/api/portal/room"
    private val mapper = ObjectMapper()
    private val day = timestamp.toLocalDate().plusDays(1)

    private lateinit var actor: Account
    private lateinit var chief: Account
    private lateinit var site: Site
    private lateinit var room: Room
    private lateinit var group: Group

    @BeforeEach
    fun setup() {
        actor = createAccount("room-actor")
        val booker = createAccount("booker")
        chief = createAccount("chief")
        createAccount("guest")
        site = SiteTestData.create(siteService, actor)
        room = roomService.create(actor, site, RoomChangeRequest("Kinderraum", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true))
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        group = groupService.create(actor, GroupChangeRequest(GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        memberService.create(actor, group, booker, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        accessService.assign(room, group)
        permit(booker, "room.book")
        permit(chief, "room.manage")
    }

    @AfterEach
    fun cleanup() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
        siteService.delete(actor, site.id)
        groupService.delete(actor, group.id)
    }

    private fun createAccount(externalId: String) =
        accountStorage.findByExternalId(externalId) ?: accountStorage.create(AccountTestData.accountRequest(name = externalId, externalId = externalId))

    private fun permit(account: Account, role: String) {
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest(role, "", setOf(role))), account)
    }

    private fun <T : Any> execute(request: MutableHttpRequest<T>, user: String?): Pair<HttpStatus, JsonNode> {
        if (user != null) request.header(USER_HEADER, user)
        return try {
            client.toBlocking().exchange<T, String>(request, String::class.java).let { Pair(it.status, mapper.readTree(it.body() ?: "")) }
        } catch (e: HttpClientResponseException) {
            Pair(e.status, mapper.readTree(""))
        }
    }

    private fun get(path: String, user: String?) = execute(HttpRequest.GET<Any>(path), user)
    private fun post(path: String, body: String, user: String?) = execute(HttpRequest.POST(path, body), user)
    private fun put(path: String, body: String, user: String?) = execute(HttpRequest.PUT(path, body), user)
    private fun delete(path: String, user: String?) = execute(HttpRequest.DELETE<Any>(path), user)

    private fun booking(from: Int, to: Int) = """{"title":"Probe","start":"${day}T$from:00:00","finish":"${day}T$to:00:00"}"""
    private fun series(from: Int, to: Int) =
        """{"title":"Probe","start":"${day}T$from:00:00","finish":"${day}T$to:00:00","frequency":"WEEKLY","validUntil":"${day.plusWeeks(2)}"}"""

    private fun menuKeys(user: String) = get("/api/portal/menu", user).second["groups"].flatMap { it["items"] }.map { it["key"].asText() }

    @Test
    fun roomsAreOnlyVisibleWithAccess() {
        val (status, rooms) = get(path, "booker")
        assertEquals(HttpStatus.OK, status)
        assertEquals(listOf(room.id), rooms.map { it["id"].asLong() })
        assertEquals("Kigoteam", rooms[0]["groups"][0]["title"].asText())
        assertFalse(rooms[0]["canManage"].asBoolean())

        val managed = get("$path/${room.id}", "chief").second
        assertTrue(managed["canManage"].asBoolean() && managed["groups"].isEmpty)

        assertEquals(0, get(path, "guest").second.size())
        listOf(
            get("$path/${room.id}", "guest"),
            get("$path/${room.id}/booking?from=$day&to=$day", "guest"),
            post("$path/${room.id}/group/${group.id}/booking", booking(10, 12), "guest"),
            post("$path/${room.id}/series/preview", series(10, 12), "guest"),
            get("$path/-1", "booker"),
        ).forEach { assertEquals(HttpStatus.NOT_FOUND, it.first) }
        assertEquals(HttpStatus.UNAUTHORIZED, get(path, null).first)
    }

    @Test
    fun bookingIsShownRejectedAndCanceled() {
        val bookings = "$path/${room.id}/booking?from=$day&to=$day"
        val create = "$path/${room.id}/group/${group.id}/booking"
        assertEquals(HttpStatus.FORBIDDEN, post(create, booking(10, 12), "chief").first)
        val (status, first) = post(create, booking(10, 12), "booker")
        assertEquals(HttpStatus.OK, status)
        assertEquals(listOf("REQUESTED", "Kinderraum", "Kigoteam"), listOf(first["status"].asText(), first["roomName"].asText(), first["group"]["title"].asText()))
        assertEquals(HttpStatus.BAD_REQUEST, post(create, booking(12, 10), "booker").first)
        assertEquals(listOf(first), get(bookings, "booker").second.toList())
        assertEquals(listOf(first), get(bookings, "chief").second.toList())
        assertEquals(0, get("$path/${room.id}/booking?from=${day.plusDays(1)}&to=${day.plusDays(1)}", "booker").second.size())
        assertEquals(HttpStatus.BAD_REQUEST, get("$path/${room.id}/booking?from=$day&to=${day.minusDays(1)}", "booker").first)

        bookingService.reject(chief, bookingService.get(first["id"].asLong())!!, "Umbau")
        assertEquals(0, get(bookings, "booker").second.size())
        val own = get("$path/booking/own", "booker").second
        assertEquals(listOf("REJECTED", "Umbau", "false"), listOf("status", "reason", "canCancel").map { own[0][it].asText() })

        val second = post(create, booking(10, 12), "booker").second["id"].asLong()
        assertEquals(HttpStatus.FORBIDDEN, delete("$path/booking/$second", "guest").first)
        val (canceled, result) = delete("$path/booking/$second", "booker")
        assertEquals(HttpStatus.OK, canceled)
        assertEquals("CANCELED", result["status"].asText())
        assertEquals(1, get("$path/booking/own", "booker").second.size())
        assertEquals(0, get("$path/booking/own", "chief").second.size())
        assertEquals(HttpStatus.NOT_FOUND, delete("$path/booking/-1", "booker").first)
    }

    @Test
    fun seriesIsPreviewedBookedAndCanceled() {
        val single = post("$path/${room.id}/group/${group.id}/booking", booking(11, 13), "booker").second["id"].asLong()
        bookingService.confirm(chief, bookingService.get(single)!!)

        val preview = post("$path/${room.id}/series/preview", series(10, 12), "booker").second
        assertEquals(listOf(false, true, true), preview.map { it["available"].asBoolean() })
        val (status, bookings) = post("$path/${room.id}/group/${group.id}/series", series(10, 12), "booker")
        assertEquals(HttpStatus.OK, status)
        assertEquals(2, bookings.size())

        val seriesId = bookings[0]["seriesId"].asLong()
        assertEquals(HttpStatus.FORBIDDEN, delete("$path/series/$seriesId", "guest").first)
        assertEquals(listOf("CANCELED", "CANCELED"), delete("$path/series/$seriesId", "chief").second.map { it["status"].asText() })
        assertEquals(HttpStatus.NOT_FOUND, delete("$path/series/-1", "booker").first)
    }

    @Test
    fun requestsAreConfirmedOrRejectedByTheManager() {
        val create = "$path/${room.id}/group/${group.id}"
        val first = post("$create/booking", booking(10, 12), "booker").second["id"].asLong()
        val second = post("$create/booking", booking(11, 13), "booker").second["id"].asLong()
        val seriesId = post("$create/series", series(10, 12), "booker").second[0]["seriesId"].asLong()
        assertEquals(0, get("$path/request", "booker").second.size())
        assertEquals(0, get("$path/request", "guest").second.size())

        val (status, requests) = get("$path/request", "chief")
        assertEquals(HttpStatus.OK, status)
        assertEquals(setOf(listOf(first, 0L, 1L), listOf(second, 0L, 1L)), requests.filter { it["seriesId"].isNull }.map { listOf(it["bookingId"].asLong(), 0L, it["occurrences"].size().toLong()) }.toSet())
        val series = requests.single { !it["seriesId"].isNull }
        assertEquals(seriesId, series["seriesId"].asLong())
        assertEquals(listOf(true, true, true), series["occurrences"].map { it["available"].asBoolean() })
        assertEquals(listOf("Kinderraum", "Kigoteam", "Probe"), listOf(series["roomName"].asText(), series["group"]["title"].asText(), series["title"].asText()))
        assertTrue(series["requestedBy"].asText().isNotBlank())

        listOf("booking/$first", "series/$seriesId").forEach {
            assertEquals(HttpStatus.FORBIDDEN, put("$path/$it/confirm", "{}", "booker").first)
            assertEquals(HttpStatus.FORBIDDEN, put("$path/$it/reject", """{"value":"Umbau"}""", "booker").first)
            assertEquals(HttpStatus.BAD_REQUEST, put("$path/$it/reject", """{"value":" "}""", "chief").first)
        }
        val (confirmed, booking) = put("$path/booking/$first/confirm", "{}", "chief")
        assertEquals(HttpStatus.OK, confirmed)
        assertEquals("CONFIRMED", booking["status"].asText())
        assertEquals(HttpStatus.BAD_REQUEST, put("$path/booking/$second/confirm", "{}", "chief").first)

        val open = get("$path/request", "chief").second
        assertEquals(2, open.size())
        assertEquals(listOf(false, true, true), open.single { !it["seriesId"].isNull }["occurrences"].map { it["available"].asBoolean() })
        assertEquals("Umbau", put("$path/booking/$second/reject", """{"value":"Umbau"}""", "chief").second["reason"].asText())
        assertEquals(listOf("REJECTED", "CONFIRMED", "CONFIRMED"), put("$path/series/$seriesId/confirm", "{}", "chief").second.map { it["status"].asText() })
        assertEquals(0, get("$path/request", "chief").second.size())

        val rejected = post("$create/series", series(14, 15), "booker").second[0]["seriesId"].asLong()
        assertEquals(listOf("Fest", "Fest", "Fest"), put("$path/series/$rejected/reject", """{"value":"Fest"}""", "chief").second.map { it["reason"].asText() })
        assertEquals(HttpStatus.NOT_FOUND, put("$path/booking/-1/confirm", "{}", "chief").first)
        assertEquals(HttpStatus.NOT_FOUND, put("$path/series/-1/confirm", "{}", "chief").first)
    }

    private fun unread(user: String) = activityService.getUnreadInfosForAccount(accountStorage.findByExternalId(user)!!).map { it.activity }.filter { it.referenceId == room.id && it.source == "room" }

    @Test
    fun requestsAndDecisionsAreReported() {
        permit(accountStorage.findByExternalId("chief")!!, "room.manage")
        val create = "$path/${room.id}/group/${group.id}"
        val first = post("$create/booking", booking(10, 12), "booker").second["id"].asLong()
        assertEquals(listOf("room.booking.requested" to "Kinderraum - Probe"), unread("chief").map { it.type to it.title })
        val seriesId = post("$create/series", series(14, 15), "booker").second[0]["seriesId"].asLong()
        assertEquals(2, unread("chief").size)
        assertTrue(unread("booker").isEmpty() && unread("guest").isEmpty())

        put("$path/booking/$first/confirm", "{}", "chief")
        assertEquals(listOf("room.booking.confirmed"), unread("booker").map { it.type })
        put("$path/series/$seriesId/reject", """{"value":"Umbau"}""", "chief")
        assertEquals(setOf("room.booking.confirmed", "room.booking.rejected"), unread("booker").map { it.type }.toSet())

        delete("$path/booking/$first", "booker")
        val direct = roomService.update(actor, room.id, RoomChangeRequest("Kinderraum", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, false))
        assertEquals("CONFIRMED", post("$path/${direct.id}/group/${group.id}/booking", booking(10, 12), "booker").second["status"].asText())
        assertEquals(2, unread("chief").size)
        assertEquals(2, unread("booker").size)

        val foreign = post("$path/${direct.id}/group/${group.id}/booking", booking(16, 17), "booker").second["id"].asLong()
        delete("$path/booking/$foreign", "chief")
        assertEquals(1, unread("booker").count { it.type == "room.booking.canceled" })
        val foreignSeries = post("$path/${direct.id}/group/${group.id}/series", series(18, 19), "booker").second[0]["seriesId"].asLong()
        delete("$path/series/$foreignSeries", "chief")
        assertEquals(2, unread("booker").count { it.type == "room.booking.canceled" })
        assertEquals(2, unread("chief").size)
    }

    @Test
    fun menuItemAndEndpointsDependOnAccessAndModules() {
        assertTrue("room" in menuKeys("booker") && "room" in menuKeys("chief"))
        assertFalse("room" in menuKeys("guest"))

        listOf("site", "group").forEach { module ->
            moduleService.setEnabled(module, false)
            assertFalse("room" in menuKeys("booker"), module)
            assertEquals(HttpStatus.NOT_FOUND, get(path, "booker").first, module)
            moduleService.setEnabled(module, true)
        }
        assertEquals(HttpStatus.OK, get(path, "booker").first)
    }
}
