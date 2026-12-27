package de.sambalmueslie.openevent.core.module.group.booking.notification

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingRuleService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.approval.RoomBookingApprovalService
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.LocalDateTime
import org.junit.jupiter.api.Test

class RoomBookingNotificationHandlerTest {

    private val now = LocalDateTime.of(2026, 1, 1, 0, 0)
    private val start = LocalDateTime.of(2026, 3, 2, 10, 0)
    private val room = Room(1, 2, "Saal", "", 0, 200, RoomType.OTHER, RoomStatus.ACTIVE, true)
    private val site = mockk<Site>()
    private val group = Group(3, GroupType.TEAM, "Kigoteam", "", "", GroupStatus.ACTIVE, 5)
    private val booker = account(10)
    private val chief = account(20)
    private val other = account(30)
    private val series = mockk<RoomBookingSeries>()

    private val bookingListener = slot<RoomBookingChangeListener>()
    private val seriesListener = slot<RoomBookingSeriesChangeListener>()
    private val bookingService = mockk<RoomBookingCrudService> { every { register(capture(bookingListener)) } returns Unit }
    private val seriesService = mockk<RoomBookingSeriesCrudService> { every { register(capture(seriesListener)) } returns Unit }
    private val accessService = mockk<RoomAccessService> { every { getManagers(room) } returns listOf(chief, other) }
    private val roomService = mockk<RoomCrudService> { every { get(1L) } returns room }
    private val siteService = mockk<SiteCrudService> { every { get(2L) } returns site }
    private val groupService = mockk<GroupCrudService> { every { get(3L) } returns group }
    private val accountService = mockk<AccountCrudService>()
    private val ruleService = mockk<RoomBookingRuleService> { every { getExpires(any()) } returns LocalDateTime.of(2026, 1, 4, 0, 0) }
    private val approvalService = mockk<RoomBookingApprovalService> { every { createLink(any(), any()) } answers { "link-${secondArg<Account>().id}" } }
    private val service = mockk<NotificationService>(relaxed = true)

    init {
        RoomBookingNotificationHandler(bookingService, seriesService, accessService, roomService, siteService, groupService, accountService, ruleService, approvalService, service)
        listOf(booker, chief, other).forEach {
            every { accountService.get(it.id) } returns it
            every { accountService.getInfo(it) } returns info(it)
        }
    }

    private fun account(id: Long) = Account(id, null, "account-$id", "", now, null, false, false)
    private fun info(account: Account) = AccountInfo(account.id, account.name, "", "${account.id}@test.de", "", "", "de")
    private fun booking(status: RoomBookingStatus, week: Long = 0, reason: String = "") =
        RoomBooking(week + 1, room.id, group.id, booker.id, null, "Probe", start.plusWeeks(week), start.plusWeeks(week).plusHours(2), status, reason, now)

    private fun content(reason: String, dates: List<String>, occupied: List<String> = emptyList()) =
        RoomBookingContent(room, site, group, "account-10", "Probe", reason, dates, occupied, "So., 4. Jan. 2026")

    private fun verifyMail(key: String, actor: Account, content: RoomBookingContent, vararg recipients: Account) {
        verify(exactly = 1) { service.process(NotificationEvent(key, actor, content), recipients.map { info(it) }) }
    }

    private fun verifyRequest(content: RoomBookingContent) {
        verifyMail("room.booking.requested", booker, content)
        listOf(chief, other).forEach {
            val event = NotificationEvent("room.booking.requested", booker, content.copy(link = "link-${it.id}"))
            verify(exactly = 1) { service.processPersonal(event, info(it)) }
        }
    }

    @Test
    fun requestIsMailedToTheManagers() {
        bookingListener.captured.handleCreated(booker, booking(RoomBookingStatus.REQUESTED))
        verifyRequest(content("", listOf("Mo., 2. März 2026, 10:00 – 12:00")))
    }

    @Test
    fun directBookingAndOwnDecisionAreNotMailed() {
        bookingListener.captured.handleCreated(booker, booking(RoomBookingStatus.CONFIRMED))
        bookingListener.captured.handleConfirmed(booker, booking(RoomBookingStatus.CONFIRMED))
        verify(exactly = 0) { service.processPersonal(any<NotificationEvent<RoomBookingContent>>(), any()) }
        verify(exactly = 0) { service.process(any<NotificationEvent<RoomBookingContent>>(), any()) }
    }

    @Test
    fun rejectionIsMailedWithTheReason() {
        bookingListener.captured.handleRejected(chief, booking(RoomBookingStatus.REJECTED, reason = "Umbau"))
        verifyMail("room.booking.rejected", chief, content("Umbau", listOf("Mo., 2. März 2026, 10:00 – 12:00")), booker)
        bookingListener.captured.handleExpired(chief, booking(RoomBookingStatus.EXPIRED))
        verifyMail("room.booking.expired", chief, content("", listOf("Mo., 2. März 2026, 10:00 – 12:00")), booker)
    }

    @Test
    fun cancellationIsMailedUnlessTheBookerCanceled() {
        val canceled = booking(RoomBookingStatus.CANCELED)
        bookingListener.captured.handleCanceled(booker, canceled)
        seriesListener.captured.handleCanceled(booker, series, listOf(canceled))
        verify(exactly = 0) { service.process(any<NotificationEvent<RoomBookingContent>>(), any()) }

        bookingListener.captured.handleCanceled(chief, canceled)
        verifyMail("room.booking.canceled", chief, content("", listOf("Mo., 2. März 2026, 10:00 – 12:00")), booker)
    }

    @Test
    fun seriesIsMailedOnceWithTheOccupiedDates() {
        val requested = listOf(booking(RoomBookingStatus.REQUESTED), booking(RoomBookingStatus.REQUESTED, 1))
        every { seriesService.getBookings(series) } returns requested
        seriesListener.captured.handleCreated(booker, series)
        val dates = listOf("Mo., 2. März 2026, 10:00 – 12:00", "Mo., 9. März 2026, 10:00 – 12:00")
        verifyRequest(content("", dates))

        val decided = listOf(booking(RoomBookingStatus.CONFIRMED), booking(RoomBookingStatus.REJECTED, 1), booking(RoomBookingStatus.CANCELED, 2))
        seriesListener.captured.handleConfirmed(chief, series, decided)
        verifyMail("room.booking.confirmed", chief, content("", dates.take(1), dates.drop(1)), booker)
    }
}
