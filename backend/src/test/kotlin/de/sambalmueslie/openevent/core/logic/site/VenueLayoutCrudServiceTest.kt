package de.sambalmueslie.openevent.core.logic.site

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutChangeListener
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.*
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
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
class VenueLayoutCrudServiceTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var venueService: VenueCrudService

    @Inject
    lateinit var service: VenueLayoutCrudService

    private val roomRequest = RoomChangeRequest("Kinderraum 1", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true)

    private val venueRequest = VenueChangeRequest("Saal", "Mit Empore", VenueStatus.ACTIVE)

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private fun seat(row: String, number: Int, id: Long? = null, type: VenueLayoutSeatType = VenueLayoutSeatType.BOOKABLE) = VenueLayoutSeatChangeRequest(id, row, number, type, null, null)

    private fun block(name: String, vararg seats: VenueLayoutSeatChangeRequest) =
        VenueLayoutBlockChangeRequest(null, VenueLayoutBlockType.SEATED, name, null, false, 10, 20, 0, seats.toList())

    private val standing = VenueLayoutBlockChangeRequest(null, VenueLayoutBlockType.STANDING, "Stehbereich", 40, true, null, null, 90, emptyList())

    private val stage = VenueLayoutBlockChangeRequest(null, VenueLayoutBlockType.STAGE, "Bühne", null, false, 400, 20, 0, emptyList(), 400, 60)

    private fun request(vararg blocks: VenueLayoutBlockChangeRequest) = VenueLayoutChangeRequest("Gottesdienst", "plan.png", 50, 100, 1, 2, blocks.toList())

    private fun VenueLayoutBlock.toRequest(seats: List<VenueLayoutSeatChangeRequest> = this.seats.map { it.toRequest() }) =
        VenueLayoutBlockChangeRequest(id, type, name, capacity, accessible, posX, posY, rotation, seats, width, height)

    private fun VenueLayoutSeat.toRequest() = VenueLayoutSeatChangeRequest(id, rowLabel, seatNumber, type, posX, posY)

    private fun createVenue(actor: Account): Venue {
        val room = roomService.create(actor, SiteTestData.create(siteService, actor), roomRequest)
        return venueService.create(actor, room, venueRequest)
    }

    @Test
    fun layoutIsCreatedWithBlocksAndSeats() {
        val actor = AccountTestData.createActor(accountStorage)
        val venue = createVenue(actor)
        val listener = mockk<VenueLayoutChangeListener>(relaxed = true)
        service.register(listener)

        val layout = service.create(actor, venue, request(block("Mitte", seat("AA", 1), seat("B", 1), seat("A", 10), seat("A", 2, type = VenueLayoutSeatType.WHEELCHAIR)), standing))

        assertEquals(VenueLayout(layout.id, venue.id, "Gottesdienst", false, "plan.png", 50, 100, 1, 2), layout)
        assertEquals(listOf(layout), service.get(venue))
        val (seated, second) = service.getPlan(layout).blocks
        assertEquals(listOf("A2", "A10", "B1", "AA1"), seated.seats.map { it.rowLabel + it.seatNumber })
        assertEquals(VenueLayoutSeatType.WHEELCHAIR, seated.seats.first().type)
        assertEquals(VenueLayoutBlock(second.id, VenueLayoutBlockType.STANDING, "Stehbereich", 40, true, null, null, 90, emptyList()), second)
        verify(exactly = 1) { listener.handleCreated(actor, layout) }
    }

    @Test
    fun seatsKeepTheirIdWhenTheLayoutChanges() {
        val actor = AccountTestData.createActor(accountStorage)
        val layout = service.create(actor, createVenue(actor), request(block("Links", seat("A", 1), seat("A", 2)), block("Rechts", seat("A", 1))))
        val (left, right) = service.getPlan(layout).blocks
        val (first, second) = left.seats
        val moved = right.seats.single()

        val updated = service.update(actor, layout.id, request(standing, left.toRequest(listOf(seat("A", 1, second.id), seat("B", 1, moved.id), seat("B", 2)))).copy(name = "Bankett"))

        assertEquals(layout.copy(name = "Bankett"), updated)
        val (stand, block) = service.getPlan(updated).blocks
        assertEquals("Stehbereich", stand.name)
        assertEquals(left.id, block.id)
        assertEquals(listOf(second.copy(seatNumber = 1), moved.copy(rowLabel = "B")), block.seats.take(2))
        assertEquals(3, block.seats.size)
        assertFalse(block.seats.any { it.id == first.id })
    }

    @Test
    fun stageKeepsItsSize() {
        val actor = AccountTestData.createActor(accountStorage)
        val venue = createVenue(actor)
        val layout = service.create(actor, venue, request(stage, block("Mitte", seat("A", 1))))
        val (created, seated) = service.getPlan(layout).blocks
        assertEquals(VenueLayoutBlock(created.id, VenueLayoutBlockType.STAGE, "Bühne", null, false, 400, 20, 0, emptyList(), 400, 60), created)

        service.update(actor, layout.id, request(created.toRequest().copy(width = 500, rotation = 15), seated.toRequest()))
        assertEquals(listOf(created.copy(width = 500, rotation = 15), seated), service.getPlan(layout).blocks)
        val copy = service.copy(actor, venue, layout, VenueLayoutCopyRequest("Kopie"))
        assertEquals(500 to 60, service.getPlan(copy).blocks.first().let { it.width to it.height })
    }

    @Test
    fun onlyOneLayoutIsTheDefault() {
        val actor = AccountTestData.createActor(accountStorage)
        val venue = createVenue(actor)
        val (first, second) = listOf("A", "B").map { service.create(actor, venue, request().copy(name = it)) }
        val other = service.setDefault(actor, service.create(actor, createVenue(actor), request()))

        assertEquals(first.copy(defaultLayout = true), service.setDefault(actor, first))
        assertEquals(second.copy(defaultLayout = true), service.setDefault(actor, second))
        assertEquals(second.copy(defaultLayout = true), service.setDefault(actor, second))
        assertEquals(listOf(false, true), service.get(venue).map { it.defaultLayout })
        assertEquals(false, service.get(first.id)?.defaultLayout)
        assertEquals(true, service.get(other.id)?.defaultLayout)
        assertTrue(service.update(actor, second.id, request()).defaultLayout)
    }

    @Test
    fun copyIsIndependent() {
        val actor = AccountTestData.createActor(accountStorage)
        val venue = createVenue(actor)
        val layout = service.setDefault(actor, service.create(actor, venue, request(block("Mitte", seat("A", 1)), standing)))
        val plan = service.getPlan(layout)

        val copy = service.copy(actor, venue, layout, VenueLayoutCopyRequest("Kopie"))

        assertEquals(layout.copy(id = copy.id, name = "Kopie", defaultLayout = false), copy)
        val blocks = service.getPlan(copy).blocks
        assertEquals(plan.blocks.map { it.name to it.seats.map { seat -> seat.rowLabel } }, blocks.map { it.name to it.seats.map { seat -> seat.rowLabel } })
        assertNotEquals(plan.blocks[0].seats[0].id, blocks[0].seats[0].id)
        service.delete(actor, copy.id)
        assertEquals(plan, service.getPlan(layout))
    }

    @Test
    fun invalidRequestsAreRejected() {
        val actor = AccountTestData.createActor(accountStorage)
        val venue = createVenue(actor)
        val layout = service.create(actor, venue, request(block("Mitte", seat("A", 1))))
        val foreign = service.getPlan(service.create(actor, venue, request(block("Fremd", seat("A", 1))))).blocks.single()
        val plan = service.getPlan(layout)
        val own = plan.blocks.single()

        listOf(
            request().copy(name = " "),
            request().copy(name = "x".repeat(256)),
            request().copy(floorUrl = "x".repeat(256)),
            request().copy(floorOpacity = 101),
            request().copy(floorScale = 0),
            request(block(" ")),
            request(block("Mitte").copy(rotation = 360)),
            request(block("Mitte").copy(capacity = 5)),
            request(standing.copy(capacity = null)),
            request(standing.copy(capacity = -1)),
            request(standing.copy(seats = listOf(seat("A", 1)))),
            request(standing.copy(width = 100, height = 50)),
            request(stage.copy(width = null)),
            request(stage.copy(height = 0)),
            request(stage.copy(width = 5001)),
            request(stage.copy(capacity = 5)),
            request(stage.copy(seats = listOf(seat("A", 1)))),
            request(block("Mitte", seat(" ", 1))),
            request(block("Mitte", seat("A", 0))),
            request(block("Mitte", seat("A", 1), seat("A", 1))),
            request(foreign.toRequest(emptyList())),
            request(block("Mitte", foreign.seats.single().toRequest())),
        ).forEach {
            assertThrows(InvalidRequestException::class.java) { service.create(actor, venue, it) }
            assertThrows(InvalidRequestException::class.java) { service.update(actor, layout.id, it) }
        }
        assertThrows(InvalidRequestException::class.java) { service.update(actor, layout.id, request(own.toRequest(), own.toRequest(emptyList()))) }
        assertThrows(InvalidRequestException::class.java) { service.update(actor, -1, request()) }
        assertEquals(plan, service.getPlan(layout))
    }

    @Test
    fun deletingTheVenueDeletesItsLayouts() {
        val actor = AccountTestData.createActor(accountStorage)
        val venue = createVenue(actor)
        val layout = service.create(actor, venue, request(block("Mitte", seat("A", 1))))
        assertEquals(layout, service.get(layout.id))

        venueService.delete(actor, venue.id)

        assertNull(service.get(layout.id))
        assertTrue(service.getPlan(layout).blocks.isEmpty())
    }
}
