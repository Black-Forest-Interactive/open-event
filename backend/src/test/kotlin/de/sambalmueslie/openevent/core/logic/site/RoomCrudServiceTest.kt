package de.sambalmueslie.openevent.core.logic.site

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.room.RoomChangeListener
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@MicronautTest
class RoomCrudServiceTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var service: RoomCrudService

    private val request = RoomChangeRequest("Kinderraum 1", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true)

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    @Test
    fun createUpdateAndDelete() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val listener = mockk<RoomChangeListener>(relaxed = true)
        service.register(listener)

        val room = service.create(actor, site, request)
        assertTrue(room.id > 0)
        assertEquals(site.id, room.siteId)
        assertEquals(request, RoomChangeRequest(room.name, room.label, room.floor, room.capacity, room.type, room.status, room.confirmationRequired))
        assertEquals(listOf(room), service.get(site))
        verify(exactly = 1) { listener.handleCreated(actor, room) }

        val updated = service.update(actor, room.id, RoomChangeRequest("Lager", "", null, null, RoomType.OTHER, RoomStatus.ARCHIVED, false))
        assertEquals(room.copy(name = "Lager", label = "", floor = null, capacity = null, type = RoomType.OTHER, status = RoomStatus.ARCHIVED, confirmationRequired = false), updated)
        assertEquals(listOf(updated), service.get(site))
        verify(exactly = 1) { listener.handleUpdated(actor, updated) }

        assertEquals(updated, service.delete(actor, room.id))
        assertNull(service.get(room.id))
        assertTrue(service.get(site).isEmpty())
        verify(exactly = 1) { listener.handleDeleted(actor, updated) }
    }

    @Test
    fun roomsAreSortedByFloorAndName() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        listOf("Ohne Etage" to null, "saal" to 0, "Zimmer" to 1, "Foyer" to 0, "Keller" to -1).forEach { (name, floor) ->
            service.create(actor, site, request.copy(name = name, floor = floor))
        }

        assertEquals(listOf("Keller", "Foyer", "saal", "Zimmer", "Ohne Etage"), service.get(site).map { it.name })
    }

    @Test
    fun invalidRequestsAreRejected() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val room = service.create(actor, site, request.copy(capacity = 0))

        listOf(
            request.copy(name = " "),
            request.copy(name = "x".repeat(256)),
            request.copy(label = "x".repeat(256)),
            request.copy(capacity = -1),
        ).forEach {
            assertThrows(InvalidRequestException::class.java) { service.create(actor, site, it) }
            assertThrows(InvalidRequestException::class.java) { service.update(actor, room.id, it) }
        }
        assertThrows(InvalidRequestException::class.java) { service.update(actor, -1, request) }
        assertEquals(listOf(room), service.get(site))
    }

    @Test
    fun deletingTheSiteDeletesOnlyItsRooms() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val other = SiteTestData.create(siteService, actor)
        val rooms = listOf("A", "B").map { service.create(actor, site, request.copy(name = it)) }
        val remaining = service.create(actor, other, request)

        siteService.delete(actor, site.id)

        rooms.forEach { assertNull(service.get(it.id)) }
        assertEquals(listOf(remaining), service.get(other))
    }
}
