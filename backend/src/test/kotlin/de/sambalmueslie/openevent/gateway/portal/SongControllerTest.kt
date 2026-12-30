package de.sambalmueslie.openevent.gateway.portal

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.song.SongAccessService
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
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
@Property(name = "test.song-controller", value = "true")
class SongControllerTest : TimeBasedTest() {

    @Singleton
    @Requires(property = "test.song-controller")
    class SongAuthenticationFetcher : AuthenticationFetcher<HttpRequest<*>> {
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
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var referenceService: ReferenceCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var siteGuard: SiteGuardService

    @Inject
    lateinit var songService: SongService

    @Inject
    lateinit var accessService: SongAccessService

    @Inject
    lateinit var moduleService: ModuleService

    private val path = "/api/portal/song"
    private val mapper = ObjectMapper()
    private lateinit var actor: Account
    private lateinit var site: Site
    private lateinit var other: Site

    @BeforeEach
    fun setup() {
        actor = createAccount("song-actor")
        createAccount("song-guest")
        site = SiteTestData.create(siteService, actor, SiteTestData.createRequest(name = "Weststadt"))
        other = SiteTestData.create(siteService, actor, SiteTestData.createRequest(name = "Nordstadt"))
        permit(createAccount("song-reader"), site, "song.read")
        permit(createAccount("song-leader"), site, "song.manage")
        permit(createAccount("song-booker"), site, "room.book")
    }

    @AfterEach
    fun cleanup() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
        songService.getAll(listOf(site, other)).forEach { songService.delete(actor, it) }
        listOf(site, other).forEach { siteService.delete(actor, it.id) }
    }

    private fun createAccount(externalId: String) =
        accountStorage.findByExternalId(externalId) ?: accountStorage.create(AccountTestData.accountRequest(name = externalId, externalId = externalId))

    private fun permit(account: Account, site: Site, role: String) {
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

    private fun song(title: String, author: String = "Testautor") = """{"title":"$title","author":"$author"}"""
    private fun link(title: String) = """{"title":"$title","url":"https://cloud.example.com/s/$title"}"""
    private fun menuKeys(user: String) = get("/api/portal/menu", user).second["groups"].flatMap { it["items"] }.map { it["key"].asText() }
    private fun createSong(title: String) = post("$path/site/${site.id}", song(title), "song-leader").second["id"].asLong()

    @Test
    fun titleAndAuthorAreEnough() {
        val (status, created) = post("$path/site/${site.id}", song(" Morgenlied "), "song-leader")
        assertEquals(HttpStatus.OK, status)
        assertEquals("Morgenlied", created["title"].asText())
        assertEquals("Testautor", created["author"].asText())
        assertTrue(listOf("key", "meter", "tempo", "duration").all { created[it] == null || created[it].isNull })
        val id = created["id"].asLong()

        val body = """{"title":"Morgenlied","author":"Testautor","key":"G","meter":"4/4","tempo":72,"duration":5,"tags":[" Kinder","hymne","kinder",""]}"""
        assertEquals(HttpStatus.OK, put("$path/$id", body, "song-leader").first)
        val changed = get("$path/$id", "song-reader").second
        assertEquals(listOf("G", "4/4", "72", "5"), listOf("key", "meter", "tempo", "duration").map { changed[it].asText() })
        assertEquals(listOf("hymne", "Kinder"), changed["tags"].map { it.asText() })
        assertFalse(changed["canManage"].asBoolean())

        put("$path/$id", song("Morgenlied"), "song-leader")
        val cleared = songService.get(id)!!
        assertTrue(cleared.key == null && cleared.meter == null && cleared.tempo == null && cleared.tags.isEmpty())
    }

    @Test
    fun invalidSongsAreRejected() {
        val long = "x".repeat(256)
        listOf(
            song(" "),
            song("Lied", " "),
            song(long),
            """{"title":"Lied","author":"A","key":"$long"}""",
            """{"title":"Lied","author":"A","tempo":0}""",
            """{"title":"Lied","author":"A","tempo":401}""",
            """{"title":"Lied","author":"A","duration":0}""",
            """{"title":"Lied","author":"A","duration":100}""",
            """{"title":"Lied","author":"A","tags":["$long"]}""",
            """{"title":"Lied","author":"A","tags":[${(1..21).joinToString { "\"t$it\"" }}]}""",
        ).forEach { assertEquals(HttpStatus.BAD_REQUEST, post("$path/site/${site.id}", it, "song-leader").first, it.take(60)) }
        assertEquals(0, get(path, "song-leader").second.size())
    }

    @Test
    fun songsAreOnlyVisibleWithPermission() {
        val second = createSong("beta")
        val first = createSong("Alpha")
        assertEquals(listOf(first, second), get(path, "song-reader").second.map { it["id"].asLong() })
        assertEquals(listOf(true, true), get(path, "song-leader").second.map { it["canManage"].asBoolean() })
        assertEquals(listOf("Weststadt" to false), get("$path/site", "song-reader").second.map { it["name"].asText() to it["canManage"].asBoolean() })
        assertEquals(listOf("Weststadt" to true), get("$path/site", "song-leader").second.map { it["name"].asText() to it["canManage"].asBoolean() })

        assertEquals(listOf(true, true, false, false), listOf("song-reader", "song-leader", "song-guest", "song-booker").map { "song" in menuKeys(it) })
        listOf("song-guest", "song-booker").forEach { user ->
            assertEquals(0, get(path, user).second.size())
            assertEquals(0, get("$path/site", user).second.size())
            listOf(get("$path/$first", user), put("$path/$first", song("X"), user), delete("$path/$first", user), post("$path/site/${site.id}", song("X"), user))
                .forEach { assertEquals(HttpStatus.NOT_FOUND, it.first) }
        }
        listOf(
            post("$path/site/${site.id}", song("X"), "song-reader"),
            put("$path/$first", song("X"), "song-reader"),
            delete("$path/$first", "song-reader"),
            post("$path/$first/reference", link("noten"), "song-reader"),
        ).forEach { assertEquals(HttpStatus.FORBIDDEN, it.first) }
        assertEquals(HttpStatus.NOT_FOUND, post("$path/site/${other.id}", song("X"), "song-leader").first)
        assertEquals(HttpStatus.UNAUTHORIZED, get(path, null).first)
        assertEquals("Alpha", songService.get(first)!!.title)
    }

    @Test
    fun archivedSitesAndTheDisabledModuleHideTheSongs() {
        val id = createSong("Alpha")
        moduleService.setEnabled("site", false)
        assertEquals(HttpStatus.NOT_FOUND, get(path, "song-leader").first)
        assertFalse("song" in menuKeys("song-leader"))
        moduleService.setEnabled("site", true)
        assertEquals(1, get(path, "song-leader").second.size())

        siteService.update(actor, site.id, SiteTestData.updateRequest())
        assertEquals(0, get(path, "song-leader").second.size())
        assertEquals(HttpStatus.NOT_FOUND, get("$path/$id", "song-leader").first)
        assertTrue(accessService.getAccess(accountStorage.findByExternalId("song-leader")!!).isEmpty())
    }

    @Test
    fun linksAreSortedAndDeletedWithTheSong() {
        val id = createSong("Alpha")
        val foreign = post("$path/${createSong("Beta")}/reference", link("fremd"), "song-leader").second["id"].asLong()
        val links = listOf("noten", "akkorde").map { post("$path/$id/reference", link(it), "song-leader").second["id"].asLong() }
        assertEquals(HttpStatus.BAD_REQUEST, post("$path/$id/reference", """{"title":"x","url":"http://cloud.example.com"}""", "song-leader").first)

        assertEquals(HttpStatus.OK, put("$path/$id/reference", links.reversed().toString(), "song-leader").first)
        assertEquals(HttpStatus.BAD_REQUEST, put("$path/$id/reference", "[${links[0]}]", "song-leader").first)
        assertEquals(HttpStatus.OK, put("$path/$id/reference/${links[0]}", link("chorsatz"), "song-leader").first)
        assertEquals(HttpStatus.NOT_FOUND, put("$path/$id/reference/$foreign", link("x"), "song-leader").first)
        assertEquals(HttpStatus.NOT_FOUND, delete("$path/$id/reference/$foreign", "song-leader").first)
        assertEquals(listOf("akkorde", "chorsatz"), get("$path/$id", "song-reader").second["references"].map { it["title"].asText() })

        assertEquals(HttpStatus.OK, delete("$path/$id/reference/${links[1]}", "song-leader").first)
        assertEquals(listOf("chorsatz"), get(path, "song-reader").second[0]["references"].map { it["title"].asText() })
        assertEquals(HttpStatus.OK, delete("$path/$id", "song-leader").first)
        assertNull(songService.get(id))
        assertNull(referenceService.get(links[0]))
        assertNotNull(referenceService.get(foreign))
    }

    @Test
    fun sitesWithSongsCannotBeDeleted() {
        val admin = getAuthentication("song-actor@test.de", "song-actor", true, "site.admin")
        val id = createSong("Alpha")
        assertThrows(InvalidRequestException::class.java) { siteGuard.delete(admin, site.id) }
        assertNotNull(siteService.get(site.id))

        delete("$path/$id", "song-leader")
        assertNotNull(siteGuard.delete(admin, site.id))
    }
}
