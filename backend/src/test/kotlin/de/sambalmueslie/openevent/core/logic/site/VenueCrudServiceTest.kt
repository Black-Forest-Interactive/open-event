package de.sambalmueslie.openevent.core.logic.site

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.venue.VenueChangeListener
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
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
class VenueCrudServiceTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var service: VenueCrudService

    private val roomRequest = RoomChangeRequest("Kinderraum 1", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true)

    private val request = VenueChangeRequest("Saal", "Mit Empore", VenueStatus.ACTIVE)

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    @Test
    fun createUpdateAndDelete() {
        val actor = AccountTestData.createActor(accountStorage)
        val room = roomService.create(actor, SiteTestData.create(siteService, actor), roomRequest)
        val listener = mockk<VenueChangeListener>(relaxed = true)
        service.register(listener)
        assertNull(service.findByRoom(room))

        val venue = service.create(actor, room, request)
        assertEquals(Venue(venue.id, room.id, "Saal", "Mit Empore", VenueStatus.ACTIVE), venue)
        assertEquals(venue, service.findByRoom(room))
        verify(exactly = 1) { listener.handleCreated(actor, venue) }

        val updated = service.update(actor, venue.id, VenueChangeRequest("Kirchsaal", "", VenueStatus.ARCHIVED))
        assertEquals(venue.copy(name = "Kirchsaal", description = "", status = VenueStatus.ARCHIVED), updated)
        verify(exactly = 1) { listener.handleUpdated(actor, updated) }

        assertEquals(updated, service.delete(actor, venue.id))
        assertNull(service.findByRoom(room))
        assertEquals(room, roomService.get(room.id))
        verify(exactly = 1) { listener.handleDeleted(actor, updated) }
    }

    @Test
    fun aRoomHasOnlyOneVenue() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val (first, second) = listOf("A", "B").map { roomService.create(actor, site, roomRequest.copy(name = it)) }
        val venues = listOf(service.create(actor, first, request), service.create(actor, second, request))

        assertThrows(InvalidRequestException::class.java) { service.create(actor, first, request) }
        assertEquals(venues, service.getByRooms(listOf(first, second)).sortedBy { it.id })
        assertTrue(service.getByRooms(emptyList()).isEmpty())
    }

    @Test
    fun invalidRequestsAreRejected() {
        val actor = AccountTestData.createActor(accountStorage)
        val room = roomService.create(actor, SiteTestData.create(siteService, actor), roomRequest)
        listOf(request.copy(name = " "), request.copy(name = "x".repeat(256))).forEach {
            assertThrows(InvalidRequestException::class.java) { service.create(actor, room, it) }
        }
        assertThrows(InvalidRequestException::class.java) { service.update(actor, -1, request) }
        assertNull(service.findByRoom(room))
    }

    @Test
    fun deletingRoomOrSiteDeletesTheVenue() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val rooms = listOf("A", "B").map { roomService.create(actor, site, roomRequest.copy(name = it)) }
        val venues = rooms.map { service.create(actor, it, request) }
        venues.forEach { assertEquals(it, service.get(it.id)) }

        roomService.delete(actor, rooms[0].id)
        assertNull(service.get(venues[0].id))
        assertEquals(venues[1], service.get(venues[1].id))
        siteService.delete(actor, site.id)
        assertNull(service.get(venues[1].id))
    }
}
