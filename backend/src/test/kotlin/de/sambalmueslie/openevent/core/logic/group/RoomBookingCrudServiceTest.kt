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
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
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
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class RoomBookingCrudServiceTest : TimeBasedTest() {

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
    lateinit var service: RoomBookingCrudService

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private val roomRequest = RoomChangeRequest("Kinderraum 1", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, true)

    private val start = timestamp.plusDays(1)

    private lateinit var actor: Account
    private lateinit var booker: Account
    private lateinit var chief: Account
    private lateinit var site: Site
    private lateinit var group: Group

    @BeforeEach
    fun setup() {
        actor = AccountTestData.createActor(accountStorage)
        booker = createAccount("booker")
        chief = createAccount("chief")
        site = SiteTestData.create(siteService, actor)
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        group = groupService.create(actor, GroupChangeRequest(GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        memberService.create(actor, group, booker, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
        permit(booker, "room.book")
        permit(chief, "room.manage")
    }

    private fun createAccount(externalId: String) = accountStorage.create(AccountTestData.accountRequest(externalId = externalId))

    private fun createRoom(confirmationRequired: Boolean): Room {
        val room = roomService.create(actor, site, roomRequest.copy(confirmationRequired = confirmationRequired))
        accessService.assign(room, group)
        return room
    }

    private fun permit(account: Account, role: String) {
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest(role, "", setOf(role))), account)
    }

    private fun request(from: Long, to: Long) = RoomBookingChangeRequest("Probe", start.plusHours(from), start.plusHours(to))

    private fun book(room: Room, from: Long, to: Long): RoomBooking = service.create(booker, room, group, request(from, to))

    private fun assertInvalid(action: () -> Unit) {
        assertThrows(InvalidRequestException::class.java) { action() }
    }

    private fun assertDenied(action: () -> Unit) {
        assertThrows(IllegalAccessException::class.java) { action() }
    }

    @Test
    fun withoutConfirmationTheFirstBookingWins() {
        val listener = mockk<RoomBookingChangeListener>(relaxed = true)
        service.register(listener)
        val room = createRoom(false)

        val booking = book(room, 2, 4)
        assertEquals(RoomBooking(booking.id, room.id, group.id, booker.id, null, "Probe", start.plusHours(2), start.plusHours(4), RoomBookingStatus.CONFIRMED, "", timestamp), booking)
        verify(exactly = 1) { listener.handleCreated(booker, booking) }

        listOf(2L to 4L, 1L to 3L, 3L to 5L, 1L to 5L).forEach { (from, to) -> assertInvalid { book(room, from, to) } }
        val before = book(room, 0, 2)
        val after = book(room, 4, 5)
        val other = book(createRoom(false), 2, 4)

        assertEquals(listOf(before, booking, after), service.get(room, start, start.plusDays(1)))
        assertEquals(listOf(booking), service.get(room, start.plusHours(2), start.plusHours(4)))
        assertEquals(RoomBookingStatus.CONFIRMED, other.status)
    }

    @Test
    fun onlyTheConfirmationBlocksTheRoom() {
        val room = createRoom(true)
        val first = book(room, 0, 2)
        val second = book(room, 1, 3)
        assertEquals(listOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.REQUESTED), listOf(first.status, second.status))

        assertDenied { service.confirm(booker, second) }
        assertDenied { service.reject(booker, second, "Belegt") }
        assertEquals(second.copy(status = RoomBookingStatus.CONFIRMED), service.confirm(chief, second))
        assertInvalid { service.confirm(chief, first) }
        assertInvalid { book(room, 0, 2) }
        assertEquals(RoomBookingStatus.REQUESTED, service.get(first.id)?.status)

        assertInvalid { service.reject(chief, first, " ") }
        assertInvalid { service.reject(chief, first, "a".repeat(256)) }
        assertEquals(first.copy(status = RoomBookingStatus.REJECTED, reason = "Belegt"), service.reject(chief, first, "Belegt"))
        assertEquals("Belegt", service.get(first.id)?.reason)
        assertInvalid { service.reject(chief, second, "Belegt") }
        assertInvalid { service.confirm(chief, first) }
        assertInvalid { service.cancel(booker, first) }
    }

    @Test
    fun creatorAndManagerCanCancel() {
        val room = createRoom(false)
        val first = book(room, 0, 2)
        assertDenied { service.cancel(actor, first) }
        assertEquals(RoomBookingStatus.CANCELED, service.cancel(booker, first).status)
        assertInvalid { service.cancel(booker, first) }

        val second = book(room, 0, 2)
        assertEquals(RoomBookingStatus.CANCELED, service.cancel(chief, second).status)
        assertEquals(RoomBookingStatus.CONFIRMED, book(room, 0, 2).status)
    }

    @Test
    fun onlyPermittedMembersCanBook() {
        val room = createRoom(false)
        assertDenied { service.create(actor, room, group, request(0, 1)) }
        assertDenied { service.create(chief, room, group, request(0, 1)) }
        accessService.revoke(room, group)
        assertDenied { book(room, 0, 1) }
        assertTrue(service.get(room, start, start.plusDays(1)).isEmpty())
    }

    @Test
    fun bookingStaysWhenTheMemberLeaves() {
        val room = createRoom(false)
        val booking = book(room, 0, 2)
        memberService.delete(actor, memberService.findByAccount(group, booker)!!.id)

        assertEquals(booking, service.get(booking.id))
        assertDenied { book(room, 4, 5) }
        assertEquals(RoomBookingStatus.CANCELED, service.cancel(booker, booking).status)
    }

    @Test
    fun invalidRequestsAreRejected() {
        val room = createRoom(false)
        listOf(
            request(0, 1).copy(title = " "),
            request(0, 1).copy(title = "x".repeat(256)),
            request(1, 1),
            request(2, 1),
            request(0, 1).copy(start = timestamp.minusMinutes(1)),
        ).forEach { assertInvalid { service.create(booker, room, group, it) } }
        val booking = book(room, 0, 1)
        assertInvalid { service.update(booker, booking.id, request(5, 6)) }
        assertEquals(listOf(booking), service.get(room, start, start.plusDays(1)))
    }

    @Test
    fun deletingRoomOrGroupDeletesTheBookings() {
        val room = createRoom(false)
        val other = createRoom(false)
        val first = book(room, 0, 1)
        val second = book(other, 0, 1)

        roomService.delete(actor, room.id)
        assertNull(service.get(first.id))
        assertEquals(second, service.get(second.id))
        groupService.delete(actor, group.id)
        assertNull(service.get(second.id))
    }
}
