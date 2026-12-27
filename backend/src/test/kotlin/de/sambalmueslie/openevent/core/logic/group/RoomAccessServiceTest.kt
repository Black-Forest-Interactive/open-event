package de.sambalmueslie.openevent.core.logic.group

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
import de.sambalmueslie.openevent.core.module.group.api.RoomAccess
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@MicronautTest
class RoomAccessServiceTest : TimeBasedTest() {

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
    lateinit var service: RoomAccessService

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private val roomRequest = RoomChangeRequest("Kinderraum 1", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true)

    private fun groupRequest(areaId: Long, status: GroupStatus = GroupStatus.ACTIVE) =
        GroupChangeRequest(GroupType.HOME, "Kigoteam", "short", "long", status, areaId, emptySet(), emptySet(), emptyMap())

    private fun createGroup(actor: Account): Group {
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        return groupService.create(actor, groupRequest(area.id), emptyMap())
    }

    private fun permit(actor: Account, site: Site, account: Account, role: String) {
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest(role, "", setOf(role))), account)
    }

    @Test
    fun assignAndRevokeGroups() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val room = roomService.create(actor, site, roomRequest)
        val other = roomService.create(actor, site, roomRequest)
        val (first, second) = List(2) { createGroup(actor) }

        service.assign(room, first)
        service.assign(room, first)
        service.assign(room, second)
        assertEquals(listOf(first, second), service.getGroups(room))
        assertTrue(service.getGroups(other).isEmpty())

        service.revoke(room, first)
        assertEquals(listOf(second), service.getGroups(room))
    }

    @Test
    fun bookingNeedsPermissionAndMembership() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val room = roomService.create(actor, site, roomRequest)
        val (kids, worship, foreign) = List(3) { createGroup(actor) }
        val withoutAccess = createGroup(actor)
        listOf(kids, worship, foreign).forEach { service.assign(room, it) }
        val account = accountStorage.create(AccountTestData.accountRequest())
        val request = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null)
        val member = memberService.create(actor, kids, account, request)
        listOf(worship, withoutAccess).forEach { memberService.create(actor, it, account, request) }

        assertTrue(service.getBookableGroups(room, account).isEmpty())
        permit(actor, site, account, "room.manage")
        permit(actor, SiteTestData.create(siteService, actor), account, "room.book")
        assertTrue(service.getBookableGroups(room, account).isEmpty())

        permit(actor, site, account, "room.book")
        assertEquals(listOf(kids, worship), service.getBookableGroups(room, account))

        memberService.update(actor, member.id, request.copy(status = MemberStatus.REQUESTED))
        assertEquals(listOf(worship), service.getBookableGroups(room, account))
        groupService.update(actor, worship.id, groupRequest(worship.areaId, GroupStatus.ENDED))
        assertTrue(service.getBookableGroups(room, account).isEmpty())
    }

    @Test
    fun archivedRoomsAndSitesCannotBeBooked() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val room = roomService.create(actor, site, roomRequest)
        val group = createGroup(actor)
        service.assign(room, group)
        permit(actor, site, actor, "room.book")
        assertEquals(listOf(group), service.getBookableGroups(room, actor))

        val archived = roomService.update(actor, room.id, roomRequest.copy(status = RoomStatus.ARCHIVED))
        assertTrue(service.getBookableGroups(archived, actor).isEmpty())
        val active = roomService.update(actor, room.id, roomRequest)
        assertEquals(listOf(group), service.getBookableGroups(active, actor))

        siteService.update(actor, site.id, SiteTestData.createRequest(status = SiteStatus.ARCHIVED))
        assertTrue(service.getBookableGroups(active, actor).isEmpty())
    }

    @Test
    fun onlyAccessibleRoomsAreListed() {
        val actor = AccountTestData.createActor(accountStorage)
        val account = accountStorage.create(AccountTestData.accountRequest())
        val (site, managed) = List(2) { SiteTestData.create(siteService, actor) }
        val group = createGroup(actor)
        memberService.create(actor, group, account, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        val room = roomService.create(actor, site, roomRequest)
        service.assign(room, group)
        val unassigned = roomService.create(actor, site, roomRequest)
        val other = roomService.create(actor, managed, roomRequest)
        roomService.create(actor, managed, roomRequest.copy(status = RoomStatus.ARCHIVED))
        assertTrue(service.getAccess(account).isEmpty())

        permit(actor, site, account, "room.book")
        permit(actor, managed, account, "room.manage")
        assertEquals(setOf(RoomAccess(room, site, listOf(group), false), RoomAccess(other, managed, emptyList(), true)), service.getAccess(account).toSet())
        assertEquals(2, service.getAccess(account).size)
        assertNull(service.getAccess(unassigned, account))
        assertNull(service.getAccess(room, actor))

        siteService.update(actor, managed.id, SiteTestData.createRequest(status = SiteStatus.ARCHIVED))
        assertEquals(listOf(room), service.getAccess(account).map { it.room })
    }

    @Test
    fun deletingGroupOrSiteRemovesTheAccess() {
        val actor = AccountTestData.createActor(accountStorage)
        val site = SiteTestData.create(siteService, actor)
        val room = roomService.create(actor, site, roomRequest)
        val (first, second) = List(2) { createGroup(actor) }
        listOf(first, second).forEach { service.assign(room, it) }

        groupService.delete(actor, first.id)
        assertEquals(listOf(second), service.getGroups(room))

        siteService.delete(actor, site.id)
        assertTrue(service.getGroups(room).isEmpty())
        assertEquals(second, groupService.get(second.id))
    }
}
