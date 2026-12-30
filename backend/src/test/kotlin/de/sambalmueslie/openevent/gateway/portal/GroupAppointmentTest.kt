package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.base.appointment.db.AppointmentRepository
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.*
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailRequest
import de.sambalmueslie.openevent.core.module.group.mail.api.GroupMailTarget
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountSetupRequest
import de.sambalmueslie.openevent.core.platform.account.api.ProfileChangeRequest
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.core.platform.notification.NotificationTemplateCrudService
import de.sambalmueslie.openevent.core.platform.notification.NotificationTypeCrudService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTemplateChangeRequest
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupAppointmentGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupMailGuardService
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class GroupAppointmentTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var moduleService: ModuleService

    @Inject
    lateinit var searchOperator: GroupSearchOperator

    @Inject
    lateinit var siteGuard: SiteGuardService

    @Inject
    lateinit var guard: GroupGuardService

    @Inject
    lateinit var menuGuard: MenuGuardService

    @Inject
    lateinit var appointmentGuard: GroupAppointmentGuardService

    @Inject
    lateinit var appointmentRepository: AppointmentRepository

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    @Inject
    lateinit var roomAccessService: RoomAccessService

    @Inject
    lateinit var bookingService: RoomBookingCrudService

    @Inject
    lateinit var appointmentService: AppointmentCrudService

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var typeService: NotificationTypeCrudService

    @Inject
    lateinit var templateService: NotificationTemplateCrudService

    @Inject
    lateinit var mailGuard: GroupMailGuardService

    private val mailSender = mockk<MailSender>(relaxed = true)

    @MockBean(MailSender::class)
    fun mailSender() = mailSender

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private val admin = getAuthentication("admin@test.de", "admin-id", true, "site.admin")
    private val leader = getAuthentication("leader@test.de", "leader-id", true, "group.read")
    private val user = getAuthentication("user@test.de", "user-id", true, "group.read")
    private val guest = getAuthentication("guest@test.de", "guest-id", true, "event.read")

    private lateinit var actor: Account
    private lateinit var site: Site
    private lateinit var other: Site
    private lateinit var request: GroupChangeRequest

    @BeforeEach
    fun setup() {
        searchOperator.rebuild()
        actor = createAccount("leader-id")
        listOf("admin-id", "user-id", "guest-id").forEach { createAccount(it) }
        site = siteService.create(actor, SiteTestData.createRequest())
        other = siteService.create(actor, SiteTestData.createRequest(name = "other"))
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        request = GroupChangeRequest(GroupType.TEAM, "Kigoteam", "short", "long", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap())
    }

    private fun createAccount(externalId: String) = accountService.setup(
        accountService.getSystemAccount(),
        AccountSetupRequest(AccountChangeRequest(externalId, "", externalId), ProfileChangeRequest(email = "$externalId@test.de", firstName = externalId, lastName = "", language = "de"))
    ).let { accountStorage.get(it.id)!! }

    private fun account(auth: Authentication) = accountStorage.findByExternalId(auth.attributes["sub"].toString())!!

    private fun createPermissionSet(site: Site, vararg roles: String) =
        siteService.createPermissionSet(actor, site, PermissionSetChangeRequest("set", "", roles.toSet()))

    private fun permit(auth: Authentication, site: Site, vararg roles: String): PermissionSet =
        createPermissionSet(site, *roles).also { permissionSetService.assign(it, account(auth)) }

    private fun createSiteGroup(visibleForAll: Boolean = false): Group =
        guard.create(leader, request).also { groupService.assign(it, site, visibleForAll) }

    private val day = timestamp.toLocalDate().plusDays(10)

    private fun appointment(hour: Int = 9) = AppointmentChangeRequest(
        "Trockenbau", "Bitte Handschuhe mitbringen", day.atTime(hour, 0), day.atTime(hour + 3, 0), "Untergeschoss", 6, day.minusDays(4), false, true, AppointmentReminder.DAY_1
    )

    private fun all(value: AppointmentChangeRequest = appointment(), roomId: Long? = null) = GroupAppointmentChangeRequest(value, true, emptySet(), roomId)

    private fun answer(value: AppointmentAnswer, reminder: AppointmentReminder? = null) = AppointmentAnswerRequest(value, reminder)

    private fun join(auth: Authentication, group: Group) =
        memberService.create(actor, group, account(auth), MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))

    private fun createRoom(group: Group, confirmationRequired: Boolean = false): Room {
        val room = roomService.create(actor, site, RoomChangeRequest("Saal", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, confirmationRequired))
        roomAccessService.assign(room, group)
        permit(leader, site, "room.book")
        return room
    }

    private fun bookings(room: Room) = bookingService.get(room, day.atStartOfDay(), day.plusDays(1).atStartOfDay())

    @Test
    fun membersAnswerTheInvitation() {
        val group = createSiteGroup()
        join(user, group)
        val created = appointmentGuard.create(leader, group.id, all())!!
        assertEquals(listOf(0, 0, 0, 2), listOf(created.yes, created.maybe, created.no, created.open))
        assertTrue(created.canManage)

        val own = appointmentGuard.getAppointments(user, group.id)!!.single()
        assertEquals(Pair(AppointmentAnswer.OPEN, AppointmentReminder.DAY_1), Pair(own.ownAnswer, own.ownReminder))
        assertEquals(Pair(true, false), Pair(own.canAnswer, own.canManage))
        assertEquals("", own.invitedBy?.email)

        val answered = appointmentGuard.answer(user, group.id, created.id, answer(AppointmentAnswer.YES, AppointmentReminder.HOURS_2))!!
        assertEquals(listOf(1, 1), listOf(answered.yes, answered.open))
        assertEquals(Pair(AppointmentAnswer.YES, AppointmentReminder.HOURS_2), Pair(answered.ownAnswer, answered.ownReminder))
        assertEquals(AppointmentReminder.HOURS_2, appointmentGuard.answer(user, group.id, created.id, answer(AppointmentAnswer.NO))!!.ownReminder)
        assertThrows<InvalidRequestException> { appointmentGuard.answer(user, group.id, created.id, answer(AppointmentAnswer.MAYBE)) }

        val answers = appointmentGuard.getAnswers(leader, group.id, created.id)!!.associate { it.account.id to it }
        assertEquals(AppointmentAnswer.NO, answers[account(user).id]?.answer)
        assertEquals(timestamp, answers[account(user).id]?.answered)
        assertNull(answers[account(leader).id]?.answered)
    }

    @Test
    fun onlyManagersChangeAppointments() {
        val group = createSiteGroup()
        val foreign = createSiteGroup()
        join(user, group)
        val id = appointmentGuard.create(leader, group.id, all())!!.id
        assertThrows<IllegalAccessException> { appointmentGuard.create(user, group.id, all()) }
        assertThrows<IllegalAccessException> { appointmentGuard.update(user, group.id, id, all()) }
        assertThrows<IllegalAccessException> { appointmentGuard.cancel(user, group.id, id) }
        assertThrows<IllegalAccessException> { appointmentGuard.getAnswers(user, group.id, id) }
        assertNull(appointmentGuard.getAppointments(guest, group.id))
        assertNull(appointmentGuard.answer(guest, group.id, id, answer(AppointmentAnswer.YES)))
        assertNull(appointmentGuard.update(leader, foreign.id, id, all()))
        assertNull(appointmentGuard.answer(leader, foreign.id, id, answer(AppointmentAnswer.YES)))

        permit(guest, site, "group.read", "group.manage")
        assertEquals(id, appointmentGuard.getAppointments(guest, group.id)!!.single().id)
        assertNull(appointmentGuard.answer(guest, group.id, id, answer(AppointmentAnswer.YES)))
        assertNotNull(appointmentGuard.cancel(guest, group.id, id))
    }

    @Test
    fun selectedMembersSeeTheAppointment() {
        val group = createSiteGroup()
        join(user, group)
        val selected = GroupAppointmentChangeRequest(appointment(), false, setOf(account(leader).id), null)
        val id = appointmentGuard.create(leader, group.id, selected)!!.id
        assertEquals(emptyList<Any>(), appointmentGuard.getAppointments(user, group.id))
        assertNull(appointmentGuard.answer(user, group.id, id, answer(AppointmentAnswer.YES)))
        join(guest, group)
        assertEquals(1, appointmentGuard.getAnswers(leader, group.id, id)!!.size)

        appointmentGuard.answer(leader, group.id, id, answer(AppointmentAnswer.YES))
        val changed = appointmentGuard.update(leader, group.id, id, selected.copy(accountIds = setOf(account(leader).id, account(user).id)))!!
        assertEquals(listOf(1, 1), listOf(changed.yes, changed.open))
        assertEquals(1, appointmentGuard.update(leader, group.id, id, selected.copy(accountIds = setOf(account(user).id)))!!.open)
        assertThrows<InvalidRequestException> { appointmentGuard.update(leader, group.id, id, selected.copy(accountIds = emptySet())) }
        assertThrows<InvalidRequestException> { appointmentGuard.update(leader, group.id, id, selected.copy(accountIds = setOf(account(admin).id))) }
    }

    @Test
    fun invitationsFollowTheMembers() {
        val group = createSiteGroup()
        val id = appointmentGuard.create(leader, group.id, all())!!.id
        val member = join(user, group)
        assertEquals(2, appointmentGuard.getAnswers(leader, group.id, id)!!.size)
        appointmentGuard.answer(user, group.id, id, answer(AppointmentAnswer.YES))
        memberService.update(actor, member.id, MemberChangeRequest(MemberRole.HOST, MemberStatus.ACTIVE, "", false, false, null))
        assertEquals(1, appointmentGuard.getAppointments(leader, group.id)!!.single().yes)

        memberService.delete(actor, member.id)
        assertEquals(1, appointmentGuard.getAnswers(leader, group.id, id)!!.size)

        every { provider.now() } returns day.atTime(10, 0)
        join(guest, group)
        assertEquals(1, appointmentGuard.getAnswers(leader, group.id, id)!!.size)
        every { provider.now() } returns timestamp
    }

    @Test
    fun movingAsksAgain() {
        val group = createSiteGroup()
        val value = appointment().copy(maybeAllowed = true)
        val id = appointmentGuard.create(leader, group.id, all(value))!!.id
        appointmentGuard.answer(leader, group.id, id, answer(AppointmentAnswer.MAYBE, AppointmentReminder.WEEK_1))
        val renamed = appointmentGuard.update(leader, group.id, id, all(value.copy(title = "Neu", reminder = AppointmentReminder.NONE)))!!
        assertEquals(Pair(AppointmentAnswer.MAYBE, AppointmentReminder.WEEK_1), Pair(renamed.ownAnswer, renamed.ownReminder))
        assertEquals(AppointmentAnswer.OPEN, appointmentGuard.update(leader, group.id, id, all(value.copy(maybeAllowed = false)))!!.ownAnswer)

        appointmentGuard.answer(leader, group.id, id, answer(AppointmentAnswer.YES, AppointmentReminder.WEEK_1))
        val moved = appointmentGuard.update(leader, group.id, id, all(appointment(14)))!!
        assertEquals(Pair(AppointmentAnswer.OPEN, AppointmentReminder.DAY_1), Pair(moved.ownAnswer, moved.ownReminder))
    }

    @Test
    fun canceledAndStartedAppointmentsAreLocked() {
        val group = createSiteGroup()
        val id = appointmentGuard.create(leader, group.id, all())!!.id
        val started = appointmentGuard.create(leader, group.id, all())!!.id
        val canceled = appointmentGuard.cancel(leader, group.id, id)!!
        assertEquals(Triple(AppointmentStatus.CANCELED, false, false), Triple(canceled.status, canceled.canAnswer, canceled.canManage))
        assertThrows<InvalidRequestException> { appointmentGuard.answer(leader, group.id, id, answer(AppointmentAnswer.YES)) }
        assertThrows<InvalidRequestException> { appointmentGuard.update(leader, group.id, id, all()) }

        every { provider.now() } returns day.atTime(9, 0)
        assertThrows<InvalidRequestException> { appointmentGuard.answer(leader, group.id, started, answer(AppointmentAnswer.YES)) }
        assertThrows<InvalidRequestException> { appointmentGuard.cancel(leader, group.id, started) }
        assertEquals(2, appointmentGuard.getAppointments(leader, group.id)!!.size)
        every { provider.now() } returns day.atTime(12, 0)
        assertEquals(0, appointmentGuard.getAppointments(leader, group.id)!!.size)
        every { provider.now() } returns timestamp
    }

    @Test
    fun startIsLocalTime() {
        val group = createSiteGroup()
        val id = appointmentGuard.create(leader, group.id, all())!!.id
        every { provider.now() } returns day.atTime(6, 59)
        assertEquals(AppointmentAnswer.YES, appointmentGuard.answer(leader, group.id, id, answer(AppointmentAnswer.YES))!!.ownAnswer)
        every { provider.now() } returns day.atTime(7, 0)
        assertThrows<InvalidRequestException> { appointmentGuard.answer(leader, group.id, id, answer(AppointmentAnswer.NO)) }
        every { provider.now() } returns timestamp
    }

    @Test
    fun invalidRequestsAreRejected() {
        val group = createSiteGroup()
        val value = appointment()
        listOf(
            value.copy(title = " "),
            value.copy(finish = value.start),
            value.copy(start = timestamp.minusHours(1)),
            value.copy(needed = 0),
            value.copy(respondUntil = day.plusDays(1)),
            value.copy(respondUntil = timestamp.toLocalDate().minusDays(1)),
            value.copy(respondUntil = null),
            value.copy(message = "x".repeat(2001)),
        ).forEach { assertThrows<InvalidRequestException> { appointmentGuard.create(leader, group.id, all(it)) } }
        guard.update(leader, group.id, request.copy(status = GroupStatus.ENDED))
        assertThrows<InvalidRequestException> { appointmentGuard.create(leader, group.id, all()) }
    }

    @Test
    fun roomFollowsTheAppointment() {
        val group = createSiteGroup()
        val room = createRoom(group)
        permit(guest, site, "group.read", "group.manage")
        val created = appointmentGuard.create(leader, group.id, all(roomId = room.id))!!
        assertEquals(Triple(room.id, "1.04", RoomBookingStatus.CONFIRMED), created.room?.let { Triple(it.id, it.label, it.status) })
        assertThrows<InvalidRequestException> { appointmentGuard.create(leader, group.id, all(roomId = room.id)) }
        assertEquals(1, appointmentGuard.getAppointments(leader, group.id)!!.size)
        val booking = bookings(room).single()

        appointmentGuard.update(leader, group.id, created.id, all(appointment().copy(title = "Neu"), room.id))
        assertEquals(booking, bookings(room).single())
        appointmentGuard.update(guest, group.id, created.id, all(appointment(10), room.id))
        val (old, moved) = bookings(room).sortedBy { it.id }
        assertEquals(RoomBookingStatus.CANCELED, old.status)
        assertEquals(Triple(RoomBookingStatus.CONFIRMED, day.atTime(10, 0), account(leader).id), Triple(moved.status, moved.start, moved.accountId))

        val canceled = appointmentGuard.cancel(guest, group.id, created.id)!!
        assertEquals(RoomBookingStatus.CANCELED, canceled.room?.status)
        assertTrue(bookings(room).all { it.status == RoomBookingStatus.CANCELED })
    }

    @Test
    fun roomCanBeRemovedAndNeedsPermission() {
        val group = createSiteGroup()
        val room = createRoom(group, true)
        val id = appointmentGuard.create(leader, group.id, all(roomId = room.id))!!.id
        assertEquals(RoomBookingStatus.REQUESTED, bookings(room).single().status)
        assertNull(appointmentGuard.update(leader, group.id, id, all())!!.room)
        assertEquals(RoomBookingStatus.CANCELED, bookings(room).single().status)

        permit(guest, site, "group.read", "group.manage")
        assertThrows<IllegalAccessException> { appointmentGuard.create(guest, group.id, all(roomId = room.id)) }
        assertThrows<InvalidRequestException> { appointmentGuard.create(leader, group.id, all(roomId = -1)) }
        assertEquals(1, appointmentGuard.getAppointments(leader, group.id)!!.size)
    }

    private fun setupTemplates() = listOf("invited", "moved", "canceled", "asked", "reminder").forEach {
        val type = typeService.findByKey("group.appointment.$it")!!
        val content = "\${content.place}|\${content.date}|\${content.link}"
        templateService.create(actor, type, NotificationTemplateChangeRequest(it, "de", content, true))
    }

    private fun mails(action: () -> Unit): List<Triple<String, String, Set<String>>> {
        val mails = mutableListOf<Mail>()
        val recipients = mutableListOf<List<MailParticipant>>()
        clearMocks(mailSender)
        every { mailSender.send(capture(mails), capture(recipients), any(), any()) } returns Unit
        action()
        return mails.zip(recipients).map { (mail, to) -> Triple(mail.subject, mail.plainText!!, to.map { it.address.substringBefore("-") }.toSet()) }
            .groupBy { it.first }.map { (subject, sent) -> Triple(subject, sent.first().second, sent.flatMap { it.third }.toSet()) }
    }

    private fun keys(action: () -> Unit) = mails(action).map { it.first to it.third }

    @Test
    fun changesAreMailedToTheInvited() {
        val group = createSiteGroup()
        val room = createRoom(group)
        join(user, group)
        join(guest, group)
        setupTemplates()
        var id = 0L
        val invited = mails { id = appointmentGuard.create(leader, group.id, all(roomId = room.id))!!.id }.single()
        assertEquals(Pair("invited", setOf("user", "guest", "leader")), Pair(invited.first, invited.third))
        assertTrue(invited.second.startsWith("Saal, 1.04, Untergeschoss|"))

        val next = roomService.create(actor, site, RoomChangeRequest("Foyer", "", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, false))
        roomAccessService.assign(next, group)
        val moved = mails { appointmentGuard.update(leader, group.id, id, all(appointment(10), next.id)) }.single()
        assertEquals(Pair("moved", setOf("user", "guest")), Pair(moved.first, moved.third))
        assertTrue(moved.second.startsWith("Foyer, Untergeschoss|") && moved.second.contains("10:00 – 13:00"))
        assertEquals(emptyList<Any>(), keys { appointmentGuard.update(leader, group.id, id, all(appointment(10).copy(title = "Neu"), next.id)) })

        appointmentGuard.answer(guest, group.id, id, answer(AppointmentAnswer.NO))
        val canceled = mails { appointmentGuard.cancel(leader, group.id, id) }.single()
        assertEquals(Pair("canceled", setOf("user")), Pair(canceled.first, canceled.third))
        assertTrue(canceled.second.startsWith("Foyer, Untergeschoss|"))
    }

    @Test
    fun remindersFollowTheAnswer() {
        val group = createSiteGroup()
        join(user, group)
        join(guest, group)
        val id = appointmentGuard.create(leader, group.id, all())!!.id
        appointmentGuard.answer(user, group.id, id, answer(AppointmentAnswer.YES))
        appointmentGuard.answer(guest, group.id, id, answer(AppointmentAnswer.YES, AppointmentReminder.HOURS_2))
        setupTemplates()
        val remind = { keys { appointmentService.remind(actor) } }

        every { provider.now() } returns day.minusDays(1).atTime(6, 59)
        assertEquals(emptyList<Any>(), remind())
        every { provider.now() } returns day.minusDays(1).atTime(7, 0)
        assertEquals(listOf("reminder" to setOf("user")), remind())
        assertEquals(emptyList<Any>(), remind())
        every { provider.now() } returns day.atTime(4, 0)
        appointmentGuard.answer(user, group.id, id, answer(AppointmentAnswer.YES))
        assertEquals(emptyList<Any>(), remind())
        every { provider.now() } returns day.atTime(5, 0)
        assertEquals(listOf("reminder" to setOf("guest")), remind())
        every { provider.now() } returns timestamp
    }

    @Test
    fun missingAnswersAreAskedAgain() {
        val group = createSiteGroup()
        join(user, group)
        join(guest, group)
        setupTemplates()
        val id = appointmentGuard.create(leader, group.id, all())!!.id
        appointmentGuard.answer(guest, group.id, id, answer(AppointmentAnswer.NO))
        val askable = { appointmentGuard.getAppointments(leader, group.id)!!.single().askable }
        assertEquals(0, askable())
        assertEquals(emptyList<Any>(), keys { appointmentGuard.askOpen(leader, group.id, id) })
        assertThrows<IllegalAccessException> { appointmentGuard.askOpen(user, group.id, id) }

        every { provider.now() } returns timestamp.plusDays(2)
        assertEquals(1, askable())
        assertEquals(listOf("asked" to setOf("user")), keys { appointmentGuard.askOpen(leader, group.id, id) })
        assertEquals(0, askable())

        val askAgain = { keys { appointmentService.askAgain(actor) } }
        val before = day.minusDays(5)
        every { provider.now() } returns before.atTime(6, 59)
        assertEquals(emptyList<Any>(), askAgain())
        every { provider.now() } returns before.atTime(7, 0)
        assertEquals(listOf("asked" to setOf("user")), askAgain())
        every { provider.now() } returns before.plusDays(1).atTime(12, 0)
        assertEquals(emptyList<Any>(), askAgain())
        every { provider.now() } returns timestamp
    }

    @Test
    fun leadersMailTheGroupOrAPart() {
        val group = createSiteGroup()
        join(user, group)
        val host = join(guest, group)
        guard.setMemberRole(leader, group.id, host.id, MemberRole.HOST)
        fun options(id: Long? = null) = mailGuard.getOptions(leader, group.id, id)!!.associate { it.target to it.amount }
        assertEquals(mapOf(GroupMailTarget.ALL to 2, GroupMailTarget.LEADERS to 1), options())

        val id = appointmentGuard.create(leader, group.id, all())!!.id
        appointmentGuard.answer(user, group.id, id, answer(AppointmentAnswer.YES))
        assertEquals(listOf(2, 1, 2, 1, 1), options().values.toList())
        val foreign = createSiteGroup()
        assertEquals(2, mailGuard.getOptions(leader, foreign.id, id)!!.size)

        fun request(target: GroupMailTarget, appointmentId: Long? = id, copy: Boolean = false) = GroupMailRequest(target, appointmentId, "Info\r\nBcc: x", "Hallo <b>zusammen</b>", copy)
        val replies = mutableListOf<Mail>()
        val sent = mails { assertEquals(1, mailGuard.send(leader, group.id, request(GroupMailTarget.ACCEPTED))!!.amount) }.single()
        assertEquals(Pair("Info Bcc: x", setOf("user")), Pair(sent.first, sent.third))
        assertTrue(sent.second.startsWith("Hallo <b>zusammen</b>\n") && sent.second.contains("Kigoteam"))
        every { mailSender.send(capture(replies), any<List<MailParticipant>>(), any(), any()) } returns Unit
        mailGuard.send(leader, group.id, request(GroupMailTarget.OPEN))
        assertEquals("leader-id@test.de", replies.single().replyTo?.address)
        assertEquals(setOf("user", "guest", "leader"), mails { mailGuard.send(leader, group.id, request(GroupMailTarget.ALL, null, true)) }.single().third)

        listOf(request(GroupMailTarget.OPEN, null), request(GroupMailTarget.ALL).copy(subject = " "), request(GroupMailTarget.ALL).copy(message = " ")).forEach {
            assertThrows<InvalidRequestException> { mailGuard.send(leader, group.id, it) }
        }
        assertThrows<InvalidRequestException> { mailGuard.send(leader, foreign.id, request(GroupMailTarget.INVITED)) }
        listOf(user, guest).forEach { assertThrows<IllegalAccessException> { mailGuard.send(it, group.id, request(GroupMailTarget.ALL)) } }
        assertEquals(listOf(false, true), listOf(guest, leader).map { guard.get(it, group.id)!!.canMailMembers })
        permit(admin, site, "group.read", "group.manage")
        assertEquals(3, mailGuard.send(admin, group.id, request(GroupMailTarget.ALL))!!.amount)
    }

    @Test
    fun appointmentsAreDeletedWithTheGroup() {
        val group = createSiteGroup()
        val room = createRoom(group)
        val id = appointmentGuard.create(leader, group.id, all(roomId = room.id))!!.id
        guard.delete(leader, group.id)
        assertTrue(appointmentRepository.findById(id).isEmpty)
    }
}
