package de.sambalmueslie.openevent.gateway.portal

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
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
@Property(name = "test.group-appointment-controller", value = "true")
class GroupAppointmentControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.group-appointment-controller")
    class GroupAppointmentAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
        override fun fetchAuthentication(request: HttpRequest<*>): Publisher<Authentication> {
            val user = request.headers[USER_HEADER] ?: return Mono.empty()
            return Mono.just(getAuthentication("$user@test.de", user, true))
        }
    }

    @Inject
    @field:Client("/")
    lateinit var client: HttpClient

    @Inject
    lateinit var responsibilityService: ResponsibilityCrudService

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
    lateinit var moduleService: ModuleService

    private val path get() = "/api/portal/group/${group.id}/appointment"
    private val mapper = ObjectMapper()
    private val day = timestamp.toLocalDate().plusDays(1)

    private lateinit var actor: Account
    private lateinit var site: Site
    private lateinit var room: Room
    private lateinit var group: Group

    @BeforeEach
    fun setup() {
        actor = createAccount("room-actor")
        val booker = createAccount("booker")
        createAccount("guest")
        site = SiteTestData.create(siteService, actor)
        room = roomService.create(actor, site, RoomChangeRequest("Kinderraum", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, false))
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        group = groupService.create(actor, GroupChangeRequest(GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        memberService.create(actor, group, booker, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        accessService.assign(room, group)
        groupService.assign(group, site, false)
        permit(actor, "room.book")
    }

    @AfterEach
    fun cleanup() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
        groupService.delete(actor, group.id)
        siteService.delete(actor, site.id)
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

    private fun appointment(from: Int, roomId: Long?) =
        """{"appointment":{"title":"Probe","message":"","start":"${day}T$from:00:00","finish":"${day}T${from + 2}:00:00","location":"","needed":2,"respondUntil":"$day","maybeAllowed":true,"askAgain":true,"reminder":"DAY_1"},"allMembers":true,"accountIds":[],"roomId":$roomId}"""

    @Test
    fun appointmentCanBeCreatedAnsweredMovedAndCanceled() {
        val (status, created) = post(path, appointment(10, room.id), "room-actor")
        assertEquals(HttpStatus.OK, status)
        val id = created["id"].asLong()
        assertEquals("CONFIRMED", created["room"]["status"].asText())
        assertEquals(id, get(path, "booker").second.single()["id"].asLong())

        val answered = put("$path/$id/answer", """{"answer":"MAYBE","reminder":"WEEK_1"}""", "booker").second
        assertEquals(listOf("MAYBE", "WEEK_1", "1"), listOf("ownAnswer", "ownReminder", "maybe").map { answered[it].asText() })
        assertEquals("YES", put("$path/$id/answer", """{"answer":"YES"}""", "booker").second["ownAnswer"].asText())
        assertEquals(setOf("YES", "OPEN"), get("$path/$id/answer", "room-actor").second.map { it["answer"].asText() }.toSet())

        val moved = put("$path/$id", appointment(11, room.id), "room-actor").second
        assertEquals(2, moved["open"].asInt())
        assertEquals("CONFIRMED", moved["room"]["status"].asText())
        assertEquals("CANCELED", delete("$path/$id", "room-actor").second["status"].asText())
        assertEquals(HttpStatus.BAD_REQUEST, put("$path/$id/answer", """{"answer":"NO"}""", "booker").first)
    }

    @Test
    fun servicesHaveTasks() {
        val task = responsibilityService.create(actor, ResponsibilityChangeRequest("Bass"))
        val tasks = path.replace("/appointment", "/task")
        val body = """[{"responsibilityId":${task.id},"needed":2}]"""
        assertEquals(HttpStatus.FORBIDDEN, put(tasks, body, "booker").first)
        assertEquals(HttpStatus.NOT_FOUND, put(tasks, body, "guest").first)
        assertEquals(HttpStatus.BAD_REQUEST, put(tasks, body.replace(":2", ":0"), "room-actor").first)
        assertEquals("Bass", put(tasks, body, "room-actor").second.single()["responsibility"]["name"].asText())
        assertEquals(2, get(tasks, "booker").second.single()["needed"].asInt())

        val created = post(path, appointment(10, null).dropLast(1) + ""","type":"SERVICE"}""", "room-actor").second
        assertEquals("SERVICE", created["type"].asText())
        assertEquals(2, created["unassigned"].size())
        val accountId = created["unassigned"].first()["account"]["id"].asLong()
        val assigned = "$path/${created["id"].asLong()}/assignment"
        assertEquals(accountId, put(assigned, """[{"accountId":$accountId,"responsibilityIds":[${task.id}]}]""", "room-actor").second["tasks"].single()["people"].single()["account"]["id"].asLong())
        assertEquals(HttpStatus.FORBIDDEN, put(assigned, "[]", "booker").first)
        responsibilityService.delete(actor, task.id)
        assertEquals(0, get(tasks, "booker").second.size())
    }

    @Test
    fun accessIsChecked() {
        val id = post(path, appointment(10, null), "room-actor").second["id"].asLong()
        assertEquals(HttpStatus.FORBIDDEN, post(path, appointment(10, null), "booker").first)
        assertEquals(HttpStatus.FORBIDDEN, get("$path/$id/answer", "booker").first)
        assertEquals(HttpStatus.FORBIDDEN, delete("$path/$id", "booker").first)
        assertEquals(HttpStatus.NOT_FOUND, get(path, "guest").first)
        assertEquals(HttpStatus.NOT_FOUND, put("$path/$id/answer", """{"answer":"YES"}""", "guest").first)
        assertEquals(HttpStatus.UNAUTHORIZED, get(path, null).first)
        moduleService.setEnabled("group", false)
        assertEquals(HttpStatus.NOT_FOUND, get(path, "room-actor").first)
    }
}
