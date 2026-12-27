package de.sambalmueslie.openevent.core.logic.group

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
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
class RoomBookingSeriesCrudServiceTest : TimeBasedTest() {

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
    lateinit var bookingService: RoomBookingCrudService

    @Inject
    lateinit var scheduleService: ScheduleCrudService

    @Inject
    lateinit var service: RoomBookingSeriesCrudService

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

    private fun weekly(weeks: Long) = RoomBookingSeriesChangeRequest("Probe", start, start.plusHours(2), ScheduleFrequency.WEEKLY, start.toLocalDate().plusWeeks(weeks - 1))

    private fun week(index: Long) = start.plusWeeks(index)

    private fun List<RoomBooking>.statuses() = map { it.status }

    private fun book(room: Room, from: Long, to: Long): RoomBooking = bookingService.create(booker, room, group, request(from, to))

    private fun assertInvalid(action: () -> Unit) {
        assertThrows(InvalidRequestException::class.java) { action() }
    }

    private fun assertDenied(action: () -> Unit) {
        assertThrows(IllegalAccessException::class.java) { action() }
    }

    @Test
    fun occupiedDatesAreShownAndSkipped() {
        val listener = mockk<RoomBookingSeriesChangeListener>(relaxed = true)
        service.register(listener)
        val room = createRoom(false)
        val blocking = bookingService.create(booker, room, group, RoomBookingChangeRequest("Fest", week(1).plusHours(1), week(1).plusHours(3)))

        val preview = service.preview(room, weekly(4))
        assertEquals(listOf(week(0), week(1), week(2), week(3)), preview.map { it.start })
        assertEquals(listOf(true, false, true, true), preview.map { it.available })
        assertEquals(listOf(blocking), bookingService.get(room, start, week(5)))

        val series = service.create(booker, room, group, weekly(4))
        verify(exactly = 1) { listener.handleCreated(booker, series) }
        val bookings = service.getBookings(series)
        assertEquals(listOf(week(0), week(2), week(3)), bookings.map { it.start })
        assertTrue(bookings.all { it.status == RoomBookingStatus.CONFIRMED && it.seriesId == series.id && it.finish == it.start.plusHours(2) && it.title == "Probe" })
        assertEquals(ScheduleFrequency.WEEKLY, scheduleService.get(series.scheduleId)?.frequency)
        assertInvalid { service.create(booker, room, group, weekly(4)) }
        assertInvalid { book(room, 1, 3) }
    }

    @Test
    fun frequenciesAreSupported() {
        val room = createRoom(false)
        val request = weekly(1).copy(validUntil = start.toLocalDate().plusYears(1))
        assertEquals(53, service.preview(room, request).size)
        assertEquals(27, service.preview(room, request.copy(frequency = ScheduleFrequency.BIWEEKLY)).size)
        val monthly = service.preview(room, request.copy(frequency = ScheduleFrequency.MONTHLY))
        assertEquals(start, monthly.first().start)
        assertTrue(monthly.size in 12..13 && monthly.all { it.start.dayOfWeek == start.dayOfWeek })
    }

    @Test
    fun seriesIsConfirmedAsAWhole() {
        val room = createRoom(true)
        val series = service.create(booker, room, group, weekly(3))
        val bookings = service.getBookings(series)
        assertEquals(List(3) { RoomBookingStatus.REQUESTED }, bookings.statuses())
        val single = bookingService.create(booker, room, group, RoomBookingChangeRequest("Fest", week(1), week(1).plusHours(1)))
        bookingService.confirm(chief, single)

        assertInvalid { bookingService.confirm(chief, bookings.first()) }
        assertInvalid { bookingService.reject(chief, bookings.first(), "Belegt") }
        assertDenied { service.confirm(booker, series) }
        assertDenied { service.reject(booker, series, "Belegt") }
        assertEquals(listOf(RoomBookingStatus.CONFIRMED, RoomBookingStatus.REJECTED, RoomBookingStatus.CONFIRMED), service.confirm(chief, series).statuses())
        assertInvalid { service.confirm(chief, series) }
        assertInvalid { service.reject(chief, series, "Belegt") }

        val rejected = service.create(booker, room, group, weekly(3).copy(start = start.minusHours(4), finish = start.minusHours(3)))
        assertInvalid { service.reject(chief, rejected, " ") }
        val result = service.reject(chief, rejected, "Umbau")
        assertEquals(List(3) { RoomBookingStatus.REJECTED }, result.statuses())
        assertTrue(result.all { it.reason == "Umbau" })
    }

    @Test
    fun singleDatesAndUpcomingDatesCanBeCanceled() {
        val room = createRoom(false)
        val series = service.create(booker, room, group, weekly(4))
        bookingService.cancel(booker, service.getBookings(series)[1])
        assertEquals(RoomBookingStatus.CONFIRMED, bookingService.create(booker, room, group, RoomBookingChangeRequest("Fest", week(1), week(1).plusHours(1))).status)

        assertDenied { service.cancel(actor, series) }
        every { provider.now() } returns week(0).plusHours(1)
        val expected = listOf(RoomBookingStatus.CONFIRMED, RoomBookingStatus.CANCELED, RoomBookingStatus.CANCELED, RoomBookingStatus.CANCELED)
        val listener = mockk<RoomBookingSeriesChangeListener>(relaxed = true)
        service.register(listener)
        val result = service.cancel(booker, series)
        assertEquals(expected, result.statuses())
        verify(exactly = 1) { listener.handleCanceled(booker, series, result.drop(2)) }
        assertInvalid { service.cancel(chief, series) }
    }

    @Test
    fun invalidRequestsAreRejected() {
        val room = createRoom(false)
        val request = weekly(3)
        listOf(
            request.copy(title = " "),
            request.copy(finish = request.start),
            request.copy(start = timestamp.minusDays(1)),
            request.copy(validUntil = start.toLocalDate().minusDays(1)),
            request.copy(validUntil = start.toLocalDate().plusYears(1).plusDays(1)),
            request.copy(finish = request.start.plusDays(8)),
        ).forEach {
            assertInvalid { service.preview(room, it) }
            assertInvalid { service.create(booker, room, group, it) }
        }
        assertDenied { service.create(chief, room, group, request) }
        assertInvalid { service.update(booker, service.create(booker, room, group, request).id, request) }
    }

    @Test
    fun deletingSeriesOrRoomDeletesTheBookings() {
        val room = createRoom(false)
        val first = service.create(booker, room, group, weekly(2))
        val booking = service.getBookings(first).first()
        assertEquals(first, service.delete(actor, first.id))
        assertNull(bookingService.get(booking.id))
        assertNull(scheduleService.get(first.scheduleId))

        val second = service.create(booker, room, group, weekly(2))
        roomService.delete(actor, room.id)
        assertNull(service.get(second.id))
        assertTrue(service.getBookings(second).isEmpty())
    }
}
