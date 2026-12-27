package de.sambalmueslie.openevent.core.logic.group

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.VenueAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.api.VenueAccess
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class VenueAccessServiceTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var venueService: VenueCrudService

    @Inject
    lateinit var service: VenueAccessService

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private fun createAccount(externalId: String) = accountStorage.create(AccountTestData.accountRequest(externalId = externalId))

    @Test
    fun venueIsOpenUntilItIsRestrictedToGroups() {
        val actor = AccountTestData.createActor(accountStorage)
        val (member, former, guest) = listOf("member", "former", "guest").map { createAccount(it) }
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        val request = GroupChangeRequest(GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap())
        val group = groupService.create(actor, request, emptyMap())
        memberService.create(actor, group, member, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        memberService.create(actor, group, former, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.INACTIVE, "", false, false, null))
        val room = roomService.create(actor, SiteTestData.create(siteService, actor), RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        val venue = venueService.create(actor, room, VenueChangeRequest("Saal", "", VenueStatus.ACTIVE))
        fun visible() = listOf(member, former, guest).map { service.isVisible(venue, it) }

        assertEquals(listOf(true, true, true), visible())
        service.assign(venue, group)
        service.assign(venue, group)
        assertEquals(VenueAccess(listOf(group), false), service.getAccess(venue))
        assertEquals(listOf(true, false, false), visible())

        groupService.update(actor, group.id, request.copy(status = GroupStatus.entries.first { it != GroupStatus.ACTIVE }))
        assertEquals(listOf(false, false, false), visible())

        service.revoke(venue, group)
        assertEquals(listOf(true, true, true), visible())
    }

    @Test
    fun deletingTheLastGroupKeepsTheVenueLocked() {
        val actor = AccountTestData.createActor(accountStorage)
        val member = createAccount("member")
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        val request = GroupChangeRequest(GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap())
        val (first, second, third) = listOf("A", "B", "C").map { title ->
            groupService.create(actor, request.copy(title = title), emptyMap()).also {
                memberService.create(actor, it, member, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
            }
        }
        val room = roomService.create(actor, SiteTestData.create(siteService, actor), RoomChangeRequest("Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true))
        val venue = venueService.create(actor, room, VenueChangeRequest("Saal", "", VenueStatus.ACTIVE))

        listOf(first, second).forEach { service.assign(venue, it) }
        groupService.delete(actor, first.id)
        assertEquals(VenueAccess(listOf(second), false), service.getAccess(venue))
        assertEquals(true, service.isVisible(venue, member))
        groupService.delete(actor, second.id)
        assertEquals(VenueAccess(emptyList(), true), service.getAccess(venue))
        assertEquals(false, service.isVisible(venue, member))

        service.assign(venue, third)
        assertEquals(VenueAccess(listOf(third), false), service.getAccess(venue))
        service.revoke(venue, third)
        assertEquals(VenueAccess(emptyList(), false), service.getAccess(venue))
        assertEquals(true, service.isVisible(venue, member))

        service.assign(venue, third)
        groupService.delete(actor, third.id)
        service.open(venue)
        assertEquals(VenueAccess(emptyList(), false), service.getAccess(venue))
    }
}
