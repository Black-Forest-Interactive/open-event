package de.sambalmueslie.openevent.gateway.external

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
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingExpireService
import de.sambalmueslie.openevent.core.module.group.booking.approval.RoomBookingApprovalService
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
import io.mockk.every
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
@Property(name = "test.external-room", value = "true")
class ExternalRoomTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.external-room")
    class ExternalRoomAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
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

    @Inject
    lateinit var approvalService: RoomBookingApprovalService

    @Inject
    lateinit var expireService: RoomBookingExpireService

    private val path = "/api/external/room"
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

    private fun booking(from: Int, to: Int) = """{"title":"Probe","start":"${day}T$from:00:00","finish":"${day}T$to:00:00"}"""
    private fun series(from: Int, to: Int) =
        """{"title":"Probe","start":"${day}T$from:00:00","finish":"${day}T$to:00:00","frequency":"WEEKLY","validUntil":"${day.plusWeeks(2)}"}"""

    private fun createLink(id: Long, account: Account = chief) = approvalService.createLink(bookingService.get(id)!!, account).substringAfterLast('/')

    private fun book(body: String, type: String = "booking") =
        post("/api/portal/room/${room.id}/group/${group.id}/$type", body, "booker").second

    private fun statuses() = get("/api/portal/room/booking/own", "booker").second.map { it["status"].asText() }

    private fun unread(user: String) = activityService.getUnreadInfosForAccount(accountStorage.findByExternalId(user)!!).map { it.activity }.filter { it.referenceId == room.id && it.source == "room" }.map { it.type }

    @Test
    fun requestIsDecidedWithoutLogin() {
        val id = book(booking(10, 12))["id"].asLong()
        val token = createLink(id)
        assertNotEquals(token, createLink(id))

        val (status, info) = get("$path/$token", null)
        assertEquals(HttpStatus.OK, status)
        assertEquals(listOf("Kinderraum", "Kigoteam", "Probe", "REQUESTED"), listOf("roomName", "groupTitle", "title", "status").map { info[it].asText() })
        assertTrue(info["occurrences"][0]["available"].asBoolean())
        assertEquals(listOf("REQUESTED"), statuses())

        assertEquals(HttpStatus.BAD_REQUEST, put("$path/$token/reject", """{"value":" "}""", null).first)
        assertEquals("CONFIRMED", put("$path/$token/confirm", "{}", null).second["status"].asText())
        assertEquals(listOf("CONFIRMED"), statuses())
        assertEquals(HttpStatus.BAD_REQUEST, put("$path/$token/reject", """{"value":"Umbau"}""", null).first)
        assertEquals("CONFIRMED", get("$path/$token", null).second["status"].asText())
    }

    @Test
    fun seriesIsDecidedAsAWhole() {
        bookingService.confirm(chief, bookingService.get(book(booking(10, 12))["id"].asLong())!!)
        val overlapping = book(series(14, 16), "series")
        bookingService.confirm(chief, bookingService.get(book(booking(15, 17))["id"].asLong())!!)
        val info = put("$path/${createLink(overlapping[0]["id"].asLong())}/confirm", "{}", null).second
        assertEquals("CONFIRMED", info["status"].asText())
        assertEquals(listOf(false, true, true), info["occurrences"].map { it["available"].asBoolean() })

        val rejected = put("$path/${createLink(book(series(18, 19), "series")[0]["id"].asLong())}/reject", """{"value":"Umbau"}""", null).second
        assertEquals(listOf("REJECTED", "Umbau"), listOf(rejected["status"].asText(), rejected["reason"].asText()))
    }

    @Test
    fun linkNeedsThePermissionAndTheModules() {
        val id = book(booking(10, 12))["id"].asLong()
        listOf("unknown", createLink(id, accountStorage.findByExternalId("booker")!!)).forEach {
            assertEquals(HttpStatus.NOT_FOUND, get("$path/$it", null).first)
            assertEquals(HttpStatus.NOT_FOUND, put("$path/$it/confirm", "{}", null).first)
        }
        val token = createLink(id)
        listOf("site", "group").forEach { module ->
            moduleService.setEnabled(module, false)
            assertEquals(HttpStatus.NOT_FOUND, put("$path/$token/confirm", "{}", null).first, module)
            moduleService.setEnabled(module, true)
        }
        siteService.getPermissionSets(site).filter { "room.manage" in it.roles }.forEach { permissionSetService.revoke(it, chief) }
        assertEquals(HttpStatus.NOT_FOUND, put("$path/$token/confirm", "{}", null).first)
        assertEquals(listOf("REQUESTED"), statuses())
    }

    @Test
    fun requestsExpireAfterThreeDays() {
        val late = """{"title":"Probe","start":"${day.plusDays(10)}T10:00:00","finish":"${day.plusDays(10)}T12:00:00"}"""
        val id = book(late)["id"].asLong()
        val token = createLink(id)
        val series = book(series(14, 16).replace("$day", "${day.plusDays(10)}").replace("${day.plusWeeks(2)}", "${day.plusWeeks(3)}"), "series")
        val confirmed = book(late.replace("T10", "T17").replace("T12", "T18"))["id"].asLong()
        bookingService.confirm(chief, bookingService.get(confirmed)!!)

        every { provider.now() } returns timestamp.plusDays(3).minusMinutes(1)
        expireService.expireRequests()
        assertEquals(series.size() + 1, statuses().count { it == "REQUESTED" })

        every { provider.now() } returns timestamp.plusDays(3)
        expireService.expireRequests()
        expireService.expireRequests()
        assertEquals(mapOf("EXPIRED" to series.size() + 1, "CONFIRMED" to 1), statuses().groupingBy { it }.eachCount())
        assertEquals(2, unread("booker").count { it == "room.booking.expired" })
        assertEquals("EXPIRED", get("$path/$token", null).second["status"].asText())
        assertEquals(HttpStatus.BAD_REQUEST, put("$path/$token/confirm", "{}", null).first)
    }

    @Test
    fun singleRequestExpiresWhenItStarts() {
        val id = book(booking(10, 12))["id"].asLong()
        val single = bookingService.get(id)!!
        every { provider.now() } returns single.start
        expireService.expireRequests()
        assertEquals("EXPIRED", bookingService.get(id)!!.status.name)
    }
}
