package de.sambalmueslie.openevent.core.logic.site

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.*
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@MicronautTest(transactional = false)
class VenueLayoutCommitTest : TimeBasedTest() {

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

    private fun request(vararg blocks: VenueLayoutBlockChangeRequest) = VenueLayoutChangeRequest("Gottesdienst", "plan.png", 50, 100, 1, 2, blocks.toList())

    private fun VenueLayoutBlock.toRequest(seats: List<VenueLayoutSeatChangeRequest> = this.seats.map { it.toRequest() }) =
        VenueLayoutBlockChangeRequest(id, type, name, capacity, accessible, posX, posY, rotation, seats)

    private fun VenueLayoutSeat.toRequest() = VenueLayoutSeatChangeRequest(id, rowLabel, seatNumber, type, posX, posY)

    @Test
    fun seatsCanSwapTheirNumbers() {
        val actor = accountStorage.create(AccountTestData.accountRequest(externalId = "venue-layout-commit"))
        val site = SiteTestData.create(siteService, actor)
        try {
            val venue = venueService.create(actor, roomService.create(actor, site, roomRequest), venueRequest)
            val seats = (1..500).map { seat("A", it) }.toTypedArray()
            val layout = service.create(actor, venue, request(block("Mitte", *seats)))
            val block = service.getPlan(layout).blocks.single()
            val reversed = block.seats.map { it.copy(seatNumber = 501 - it.seatNumber) }

            service.update(actor, layout.id, request(block.toRequest(reversed.map { it.toRequest() })))

            assertEquals(reversed.reversed(), service.getPlan(layout).blocks.single().seats)
        } finally {
            siteService.delete(actor, site.id)
            accountStorage.delete(actor.id)
        }
    }
}
