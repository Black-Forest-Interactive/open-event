package de.sambalmueslie.openevent.gateway.backoffice

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.api.VenueAccess
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.data.model.Pageable
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

@MicronautTest
class SiteGuardServiceTest : TimeBasedTest() {

    @Inject
    lateinit var guard: SiteGuardService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var accountStorage: AccountStorage

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private val admin = getAuthentication("admin@test.de", "site.admin")
    private val permissionSetRequest = PermissionSetChangeRequest("Leitung", "", setOf("group.read"))

    private fun createAccount(externalId: String) = accountStorage.create(AccountTestData.accountRequest(externalId = externalId))

    private fun createGroup(leader: Account): Group {
        val area = areaService.create(leader, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        val request = GroupChangeRequest(GroupType.TEAM, "Leitungskreis", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap())
        return groupService.create(leader, request, emptyMap())
    }

    @Test
    fun sitesAreManaged() {
        createAccount("external-id")
        val site = guard.create(admin, SiteTestData.createRequest())
        assertEquals(site, guard.get(admin, site.id))
        assertTrue(site in guard.getAll(admin, Pageable.from(0)).content)
        assertEquals(site.addressId, guard.getAddress(admin, site.id)?.id)

        val updated = guard.update(admin, site.id, SiteTestData.updateRequest())
        assertEquals("site-update", updated.name)
        assertEquals(updated, guard.delete(admin, site.id))
        assertNull(guard.get(admin, site.id))
    }

    @Test
    fun permissionSetsAreOnlyReachableThroughTheirSite() {
        val account = createAccount("external-id")
        val site = guard.create(admin, SiteTestData.createRequest())
        val other = guard.create(admin, SiteTestData.createRequest())
        val group = createGroup(account)
        val permissionSet = guard.createPermissionSet(admin, site.id, permissionSetRequest)!!

        assertEquals(listOf(permissionSet), guard.getPermissionSets(admin, site.id))
        assertEquals(emptyList<Any>(), guard.getPermissionSets(admin, other.id))
        assertNull(guard.updatePermissionSet(admin, other.id, permissionSet.id, permissionSetRequest))
        assertNull(guard.getAccounts(admin, other.id, permissionSet.id))
        assertNull(guard.assignAccount(admin, other.id, permissionSet.id, account.id))
        assertNull(guard.assignGroup(admin, other.id, permissionSet.id, group.id))
        assertNull(guard.deletePermissionSet(admin, other.id, permissionSet.id))
        assertNull(guard.assignAccount(admin, site.id, permissionSet.id, -1))
        assertNull(guard.assignGroup(admin, site.id, permissionSet.id, -1))
        assertEquals(emptyList<Any>(), guard.getAccounts(admin, site.id, permissionSet.id))

        assertEquals("Team", guard.updatePermissionSet(admin, site.id, permissionSet.id, permissionSetRequest.copy(name = "Team"))?.name)
        assertEquals("Team", guard.deletePermissionSet(admin, site.id, permissionSet.id)?.name)
        assertEquals(emptyList<Any>(), guard.getPermissionSets(admin, site.id))
    }

    @Test
    fun accountsAndGroupsAreAssigned() {
        createAccount("external-id")
        val leader = createAccount("leader")
        val visitor = createAccount("visitor")
        val group = createGroup(leader)
        val site = guard.create(admin, SiteTestData.createRequest())
        val permissionSet = guard.createPermissionSet(admin, site.id, permissionSetRequest)!!

        guard.assignAccount(admin, site.id, permissionSet.id, visitor.id)
        assertTrue(siteService.hasRole(site, visitor, SiteRole.GROUP_READ))
        assertEquals(listOf(group), guard.assignGroup(admin, site.id, permissionSet.id, group.id))
        assertTrue(siteService.hasRole(site, leader, SiteRole.GROUP_READ))

        val accounts = guard.getAccounts(admin, site.id, permissionSet.id)!!
        assertEquals(mapOf(leader.id to listOf(group), visitor.id to emptyList()), accounts.associate { it.account.id to it.groups })

        assertThrows(InvalidRequestException::class.java) { guard.revokeAccount(admin, site.id, permissionSet.id, leader.id) }
        assertTrue(siteService.hasRole(site, leader, SiteRole.GROUP_READ))
        assertEquals(listOf(leader.id), guard.revokeAccount(admin, site.id, permissionSet.id, visitor.id)?.map { it.account.id })
        assertFalse(siteService.hasRole(site, visitor, SiteRole.GROUP_READ))

        assertEquals(emptyList<Any>(), guard.revokeGroup(admin, site.id, permissionSet.id, group.id))
        assertFalse(siteService.hasRole(site, leader, SiteRole.GROUP_READ))
    }

    @Test
    fun roomsAreOnlyReachableThroughTheirSite() {
        createAccount("external-id")
        val site = guard.create(admin, SiteTestData.createRequest())
        val other = guard.create(admin, SiteTestData.createRequest())
        val request = RoomChangeRequest("Kinderraum", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true)
        val room = guard.createRoom(admin, site.id, request)!!

        assertEquals(listOf(room), guard.getRooms(admin, site.id))
        assertEquals(emptyList<Any>(), guard.getRooms(admin, other.id))
        assertNull(guard.updateRoom(admin, other.id, room.id, request.copy(name = "Saal")))
        assertNull(guard.deleteRoom(admin, other.id, room.id))
        assertEquals(listOf(room), guard.getRooms(admin, site.id))

        assertEquals(room.copy(name = "Saal"), guard.updateRoom(admin, site.id, room.id, request.copy(name = "Saal")))
        assertEquals("Saal", guard.deleteRoom(admin, site.id, room.id)?.name)
        assertEquals(emptyList<Any>(), guard.getRooms(admin, site.id))
    }

    @Test
    fun venuesBelongToTheirRoom() {
        val group = createGroup(createAccount("external-id"))
        val site = guard.create(admin, SiteTestData.createRequest())
        val other = guard.create(admin, SiteTestData.createRequest())
        val room = guard.createRoom(admin, site.id, RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))!!
        val request = VenueChangeRequest("Saal", "Mit Empore", VenueStatus.ACTIVE)
        assertEquals(emptyList<Any>(), guard.getVenues(admin, site.id))
        assertNull(guard.getVenueGroups(admin, site.id, room.id))
        assertNull(guard.deleteVenue(admin, site.id, room.id))
        assertNull(guard.updateVenue(admin, other.id, room.id, request))

        val venue = guard.updateVenue(admin, site.id, room.id, request)!!
        assertEquals(room.id, venue.roomId)
        val updated = guard.updateVenue(admin, site.id, room.id, request.copy(name = "Kirchsaal"))
        assertEquals(venue.copy(name = "Kirchsaal"), updated)
        assertEquals(listOf(updated), guard.getVenues(admin, site.id))
        assertEquals(emptyList<Any>(), guard.getVenues(admin, other.id))

        assertNull(guard.assignVenueGroup(admin, other.id, room.id, group.id))
        assertNull(guard.assignVenueGroup(admin, site.id, room.id, -1))
        assertEquals(VenueAccess(listOf(group), false), guard.assignVenueGroup(admin, site.id, room.id, group.id))
        assertEquals(emptyList<Any>(), guard.getRoomGroups(admin, site.id, room.id))
        assertNull(guard.revokeVenueGroup(admin, other.id, room.id, group.id))
        assertEquals(VenueAccess(listOf(group), false), guard.getVenueGroups(admin, site.id, room.id))
        assertEquals(VenueAccess(emptyList(), false), guard.revokeVenueGroup(admin, site.id, room.id, group.id))
        guard.assignVenueGroup(admin, site.id, room.id, group.id)
        assertNull(guard.openVenue(admin, other.id, room.id))
        assertEquals(VenueAccess(emptyList(), false), guard.openVenue(admin, site.id, room.id))

        assertNull(guard.deleteVenue(admin, other.id, room.id))
        assertEquals(updated, guard.deleteVenue(admin, site.id, room.id))
        assertEquals(emptyList<Any>(), guard.getVenues(admin, site.id))
    }

    @Test
    fun groupsAreAssignedToRooms() {
        val group = createGroup(createAccount("external-id"))
        val site = guard.create(admin, SiteTestData.createRequest())
        val other = guard.create(admin, SiteTestData.createRequest())
        val room = guard.createRoom(admin, site.id, RoomChangeRequest("Kinderraum", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true))!!

        assertNull(guard.getRoomGroups(admin, other.id, room.id))
        assertNull(guard.assignRoomGroup(admin, other.id, room.id, group.id))
        assertNull(guard.assignRoomGroup(admin, site.id, room.id, -1))
        assertEquals(emptyList<Any>(), guard.getRoomGroups(admin, site.id, room.id))

        assertEquals(listOf(group), guard.assignRoomGroup(admin, site.id, room.id, group.id))
        assertNull(guard.revokeRoomGroup(admin, other.id, room.id, group.id))
        assertEquals(listOf(group), guard.getRoomGroups(admin, site.id, room.id))
        assertEquals(emptyList<Any>(), guard.revokeRoomGroup(admin, site.id, room.id, group.id))
        assertEquals(emptyList<Any>(), guard.getRoomGroups(admin, site.id, room.id))
    }
}
