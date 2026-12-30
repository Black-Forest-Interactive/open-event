package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.api.SettingsAPI
import de.sambalmueslie.openevent.core.base.absence.api.AbsenceChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.*
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.room.api.RoomType
import de.sambalmueslie.openevent.core.module.worship.kids.KidsAssignmentMailService
import de.sambalmueslie.openevent.core.module.worship.kids.api.*
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountSetupRequest
import de.sambalmueslie.openevent.core.platform.account.api.ProfileChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.NotificationTemplateCrudService
import de.sambalmueslie.openevent.core.platform.notification.NotificationTypeCrudService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTemplateChangeRequest
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.external.kids.ExternalKidsService
import de.sambalmueslie.openevent.gateway.portal.account.AbsenceGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupAppointmentGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.gateway.portal.kids.KidsDayInfo
import de.sambalmueslie.openevent.gateway.portal.kids.KidsGuardService
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.settings.api.SettingChangeRequest
import de.sambalmueslie.openevent.infrastructure.settings.api.ValueType
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.LocalTime

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class KidsTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var searchOperator: GroupSearchOperator

    @Inject
    lateinit var guard: GroupGuardService

    @Inject
    lateinit var kidsGuard: KidsGuardService

    @Inject
    lateinit var appointmentGuard: GroupAppointmentGuardService

    @Inject
    lateinit var appointmentService: AppointmentCrudService

    @Inject
    lateinit var typeService: NotificationTypeCrudService

    @Inject
    lateinit var templateService: NotificationTemplateCrudService

    @Inject
    lateinit var assignmentMailService: KidsAssignmentMailService

    @Inject
    lateinit var external: ExternalKidsService

    @Inject
    lateinit var settingsService: SettingsService

    @Inject
    lateinit var absenceGuard: AbsenceGuardService

    @Inject
    lateinit var menuGuard: MenuGuardService

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var referenceService: ReferenceCrudService

    @Inject
    lateinit var responsibilityService: ResponsibilityCrudService

    @Inject
    lateinit var roomService: RoomCrudService

    private val mailSender = mockk<MailSender>(relaxed = true)

    @MockBean(MailSender::class)
    fun mailSender() = mailSender

    private val geoResolver = mockk<GeoLocationResolver>()

    @MockBean(GeoLocationResolver::class)
    fun geoResolver() = geoResolver

    init {
        every { geoResolver.get(any(), any(), any(), any(), any()) } returns null
    }

    private val leader = getAuthentication("leader@test.de", "leader-id", true, "group.read")
    private val user = getAuthentication("user@test.de", "user-id", true, "group.read")
    private val guest = getAuthentication("guest@test.de", "guest-id", true, "group.read")

    private lateinit var actor: Account
    private lateinit var site: Site
    private lateinit var request: GroupChangeRequest
    private lateinit var group: Group

    private val sunday = LocalDate.of(2023, 8, 6)
    private val first = KidsServiceChangeRequest(LocalTime.of(9, 30), LocalTime.of(10, 50), 2)
    private val second = KidsServiceChangeRequest(LocalTime.of(11, 30), LocalTime.of(12, 50), 3)

    @BeforeEach
    fun setup() {
        searchOperator.rebuild()
        actor = createAccount("leader-id")
        listOf("user-id", "guest-id").forEach { createAccount(it) }
        site = siteService.create(actor, SiteTestData.createRequest())
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        request = GroupChangeRequest(GroupType.KIDS, "Entdecker", "short", "long", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap())
        group = createGroup()
        memberService.create(actor, group, accountStorage.findByExternalId("user-id")!!, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
    }

    private fun createAccount(externalId: String) = accountService.setup(
        accountService.getSystemAccount(),
        AccountSetupRequest(AccountChangeRequest(externalId, "", externalId), ProfileChangeRequest(email = "$externalId@test.de", firstName = externalId, lastName = "", language = "de"))
    ).let { accountStorage.get(it.id)!! }

    private fun createGroup(value: GroupChangeRequest = request) = guard.create(leader, value).also { groupService.assign(it, site, true) }

    private fun createRoom(target: Site) = roomService.create(actor, target, RoomChangeRequest("Arche", "1.04", 1, 20, RoomType.KIDS, RoomStatus.ACTIVE, false))

    private fun configure(target: Group = group, minAge: Int = 6, maxAge: Int = 9) =
        kidsGuard.updateGroup(leader, target.id, KidsGroupChangeRequest(minAge, maxAge, null, emptyList()))!!

    private fun plan(weeks: Long = 0, vararg services: KidsServiceChangeRequest = arrayOf(second, first)) =
        kidsGuard.planDays(leader, group.id, KidsDayPlanRequest(sunday, sunday.plusWeeks(weeks), services.toList()))!!

    private fun day(id: Long) = kidsGuard.getDay(user, group.id, id)!!

    @Test
    fun ageGroupsHaveRoomAndTasks() {
        assertNull(kidsGuard.getGroup(leader, group.id))
        val room = createRoom(site)
        val tasks = listOf("Basteln", "Spiele").map { responsibilityService.create(actor, ResponsibilityChangeRequest(it), emptyMap()) }
        val value = KidsGroupChangeRequest(6, 9, room.id, tasks.map { it.id }.reversed())
        val info = kidsGuard.updateGroup(leader, group.id, value)!!
        assertEquals(listOf("Entdecker", 6, 9, "Arche"), listOf(info.title, info.minAge, info.maxAge, info.room?.name))
        assertEquals(tasks.reversed(), info.responsibilities)
        assertEquals(tasks, kidsGuard.updateGroup(leader, group.id, value.copy(responsibilityIds = tasks.map { it.id }))!!.responsibilities)

        val young = createGroup(request.copy(title = "Schätze"))
        configure(young, 3, 5)
        assertEquals(listOf(young.id, group.id), kidsGuard.getGroups(leader).map { it.groupId })
        assertEquals(listOf(false to false, true to false), kidsGuard.getGroups(user).map { it.canRead to it.canManage })

        assertThrows<IllegalAccessException> { kidsGuard.updateGroup(user, group.id, value) }
        val foreign = createRoom(siteService.create(actor, SiteTestData.createRequest(name = "other")))
        listOf(value.copy(minAge = -1), value.copy(minAge = 10), value.copy(maxAge = 100), value.copy(roomId = foreign.id), value.copy(roomId = 0), value.copy(responsibilityIds = listOf(0)), value.copy(responsibilityIds = listOf(tasks[0].id, tasks[0].id)))
            .forEach { assertThrows<InvalidRequestException>(it.toString()) { kidsGuard.updateGroup(leader, group.id, it) } }
        val team = createGroup(request.copy(type = GroupType.TEAM))
        assertThrows<InvalidRequestException> { configure(team) }

        responsibilityService.delete(actor, tasks[0].id)
        assertEquals(listOf(tasks[1]), kidsGuard.getGroup(user, group.id)!!.responsibilities)
    }

    @Test
    fun sundaysArePlannedWithoutAskingAnybody() {
        configure()
        clearMocks(mailSender)
        val days = plan(2)
        assertEquals(listOf(0L, 1L, 2L).map { sunday.plusWeeks(it) }, days.map { it.date })
        assertEquals(listOf(sunday.atTime(9, 30) to 2, sunday.atTime(11, 30) to 3), days.first().services.map { it.start to it.needed })
        assertEquals(listOf(sunday.plusWeeks(3)), plan(3).map { it.date })
        assertThrows<InvalidRequestException> { plan(3) }
        assertEquals(4, kidsGuard.getDays(user, group.id, null)!!.size)
        assertEquals(3, kidsGuard.getDays(user, group.id, sunday.plusDays(1))!!.size)

        assertEquals(0, days.flatMap { it.services }.sumOf { service -> appointmentService.getInvitations(appointmentService.get(service.appointmentId)!!).size })
        assertEquals(emptyList<Any>(), appointmentGuard.getAppointments(user, group.id))
        verify(exactly = 0) { mailSender.send(any(), any(), any<List<MailParticipant>>(), any(), any()) }
    }

    @Test
    fun overviewShowsTheNextSundayToMembers() {
        fun keys(auth: Authentication) = menuGuard.get(auth).groups.flatMap { it.items }.map { it.key }
        assertEquals(listOf(false, false), listOf(leader, user).map { "kids" in keys(it) })
        configure()
        assertEquals(listOf(true, true, false), listOf(leader, user, guest).map { "kids" in keys(it) })
        assertNull(kidsGuard.getGroup(user, group.id)!!.next)
        plan(1)
        assertEquals(listOf(sunday, sunday, null), listOf(leader, user, guest).map { kidsGuard.getGroups(it).single().next?.date })
        assertEquals(listOf(true, true, false), listOf(leader, user, guest).map { kidsGuard.getGroups(it).single().member })
        every { provider.now() } returns sunday.atTime(20, 0)
        assertEquals(sunday, kidsGuard.getGroup(user, group.id)!!.next?.date)
        every { provider.now() } returns sunday.plusDays(1).atTime(8, 0)
        assertEquals(sunday.plusWeeks(1), kidsGuard.getGroup(user, group.id)!!.next?.date)
    }

    @Test
    fun planIsChecked() {
        configure()
        val value = KidsDayPlanRequest(sunday, sunday, listOf(first))
        listOf(
            value.copy(until = sunday.minusDays(1)), value.copy(until = sunday.plusWeeks(53)), value.copy(from = timestamp.toLocalDate().minusDays(7)),
            value.copy(services = emptyList()), value.copy(services = listOf(first, first)), value.copy(services = listOf(first.copy(finish = first.start))), value.copy(services = listOf(first.copy(needed = 0)))
        ).forEach { assertThrows<InvalidRequestException>(it.toString()) { kidsGuard.planDays(leader, group.id, it) } }
        assertThrows<IllegalAccessException> { kidsGuard.planDays(user, group.id, value) }
        assertThrows<IllegalAccessException> { kidsGuard.getDays(guest, group.id, null) }
        assertNull(kidsGuard.planDays(leader, createGroup().id, value))
    }

    @Test
    fun themeAndCancellation() {
        configure()
        val planned = plan().single()
        val changed = kidsGuard.updateDay(leader, group.id, planned.id, KidsDayChangeRequest("Jona 1", "Kleingruppe", "Schulstart"))!!
        assertEquals(listOf("Jona 1", "Kleingruppe", "Schulstart"), listOf(changed.theme, changed.program, changed.note))
        assertEquals(changed, day(planned.id))
        assertThrows<InvalidRequestException> { kidsGuard.updateDay(leader, group.id, planned.id, KidsDayChangeRequest("a".repeat(256), "", "")) }
        assertThrows<IllegalAccessException> { kidsGuard.updateDay(user, group.id, planned.id, KidsDayChangeRequest("", "", "")) }

        val canceled = kidsGuard.setCanceled(leader, group.id, planned.id, true)!!
        assertEquals(setOf(AppointmentStatus.CANCELED), canceled.services.map { it.status }.toSet())
        assertThrows<InvalidRequestException> { kidsGuard.addService(leader, group.id, planned.id, first) }
        val active = kidsGuard.setCanceled(leader, group.id, planned.id, false)!!
        assertEquals(planned.services.map { listOf(it.start, it.finish, it.needed, AppointmentStatus.ACTIVE) }, active.services.map { listOf(it.start, it.finish, it.needed, it.status) })
        assertEquals("Jona 1", active.theme)

        val other = createGroup().also { configure(it) }
        assertNull(kidsGuard.setCanceled(leader, other.id, planned.id, true))
    }

    @Test
    fun servicesOfADayChange() {
        configure()
        val id = plan(0, first).single().id
        val added = kidsGuard.addService(leader, group.id, id, second)!!
        assertThrows<InvalidRequestException> { kidsGuard.addService(leader, group.id, id, second) }
        assertThrows<InvalidRequestException> { kidsGuard.updateService(leader, group.id, id, added.appointmentId, first) }
        val moved = kidsGuard.updateService(leader, group.id, id, added.appointmentId, second.copy(start = LocalTime.of(11, 15), needed = null))!!
        assertEquals(sunday.atTime(11, 15) to null, moved.start to moved.needed)
        assertEquals(AppointmentStatus.CANCELED, kidsGuard.cancelService(leader, group.id, id, added.appointmentId)!!.status)
        assertEquals(listOf(AppointmentStatus.ACTIVE, AppointmentStatus.CANCELED), day(id).services.map { it.status })
        assertThrows<IllegalAccessException> { kidsGuard.cancelService(user, group.id, id, added.appointmentId) }
    }

    @Test
    fun childrenAreCountedOnceTheServiceHasStarted() {
        configure()
        val planned = plan().single()
        val service = planned.services.first().appointmentId
        assertThrows<InvalidRequestException> { kidsGuard.setChildren(user, group.id, planned.id, service, 12) }
        every { provider.now() } returns sunday.atTime(7, 30)
        assertEquals(12, kidsGuard.setChildren(user, group.id, planned.id, service, 12)!!.children)
        assertEquals(listOf(12, null), day(planned.id).services.map { it.children })
        listOf(-1, 1000).forEach { assertThrows<InvalidRequestException> { kidsGuard.setChildren(user, group.id, planned.id, service, it) } }
        assertThrows<IllegalAccessException> { kidsGuard.setChildren(guest, group.id, planned.id, service, 5) }
        assertNull(kidsGuard.setChildren(user, group.id, planned.id, service, null)!!.children)
    }

    private fun mails(action: () -> Unit): List<Pair<String, Set<String>>> {
        val mails = mutableListOf<Mail>()
        val recipients = mutableListOf<List<MailParticipant>>()
        clearMocks(mailSender)
        every { mailSender.send(capture(mails), capture(recipients), any(), any()) } returns Unit
        action()
        return mails.zip(recipients).map { (mail, to) -> "${mail.subject}|${mail.plainText}" to to.map { it.address.substringBefore("-") }.toSet() }
            .groupBy({ it.first }, { it.second }).map { (content, to) -> content to to.flatten().toSet() }
    }

    private fun setupTemplates() = listOf("started", "asked").forEach {
        val type = typeService.findByKey("kids.poll.$it")!!
        templateService.create(actor, type, NotificationTemplateChangeRequest(it, "de", "\${content.amount}|\${content.from}|\${content.until}|\${content.respondUntil}", true))
    }

    private fun join(externalId: String) =
        memberService.create(actor, group, accountStorage.findByExternalId(externalId)!!, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))

    private fun answer(auth: Authentication, appointmentId: Long, answer: AppointmentAnswer) =
        appointmentGuard.answer(auth, group.id, appointmentId, AppointmentAnswerRequest(answer, null))

    private val poll = KidsPollRequest(sunday, sunday.plusWeeks(1), sunday.minusDays(3))

    @Test
    fun pollAsksOnceForAllServices() {
        configure()
        setupTemplates()
        plan(2)
        assertEquals(6, kidsGuard.getPoll(leader, group.id)!!.services.count { !it.asked })
        assertEquals(0, kidsGuard.getPoll(user, group.id)!!.services.size)

        val started = mails { kidsGuard.startPoll(leader, group.id, poll) }
        assertEquals(listOf("started|4|So., 6. Aug. 2023|So., 13. Aug. 2023|Do., 3. Aug. 2023" to setOf("user")), started)
        val own = kidsGuard.getPoll(user, group.id)!!
        assertEquals(List(4) { AppointmentAnswer.OPEN }, own.services.map { it.ownAnswer })
        assertEquals(setOf(poll.respondUntil), own.services.map { it.respondUntil }.toSet())
        assertEquals(emptyList<Any>(), appointmentGuard.getAppointments(user, group.id))

        assertEquals(emptyList<Any>(), mails { kidsGuard.startPoll(leader, group.id, poll) })
        join("guest-id")
        val extended = mails { kidsGuard.startPoll(leader, group.id, poll.copy(until = sunday.plusWeeks(2))) }
        assertEquals(listOf(setOf("user", "guest")), extended.map { it.second })
        assertEquals(6, kidsGuard.getPoll(guest, group.id)!!.services.size)
    }

    @Test
    fun answersAreShownWithNames() {
        configure()
        join("guest-id")
        plan()
        val (first, second) = kidsGuard.startPoll(leader, group.id, poll)!!.services.map { it.appointmentId }
        answer(user, first, AppointmentAnswer.YES)
        answer(user, second, AppointmentAnswer.NO)
        answer(guest, first, AppointmentAnswer.MAYBE)

        fun answers(auth: Authentication) = kidsGuard.getPoll(auth, group.id)!!.services.map { service -> service.answers.associate { it.account.firstName to it.answer } }
        assertEquals(listOf(mapOf("guest-id" to AppointmentAnswer.MAYBE, "user-id" to AppointmentAnswer.YES), emptyMap()), answers(user))
        assertEquals(mapOf("guest-id" to AppointmentAnswer.OPEN, "leader-id" to AppointmentAnswer.OPEN, "user-id" to AppointmentAnswer.NO), answers(leader)[1])
        assertEquals(setOf(""), kidsGuard.getPoll(leader, group.id)!!.services.flatMap { it.answers }.map { it.account.email }.toSet())

        val dayId = kidsGuard.getDays(leader, group.id, null)!!.single().id
        kidsGuard.updateService(leader, group.id, dayId, first, KidsServiceChangeRequest(LocalTime.of(9, 30), LocalTime.of(10, 50), 5))
        val changed = kidsGuard.getPoll(user, group.id)!!.services.first()
        assertEquals(Triple(5, poll.respondUntil, AppointmentAnswer.YES), Triple(changed.needed, changed.respondUntil, changed.ownAnswer))

        memberService.findByAccount(group, accountStorage.findByExternalId("user-id")!!)!!.let { memberService.delete(actor, it.id) }
        assertEquals(setOf("guest-id", "leader-id"), answers(leader).flatMap { it.keys }.toSet())
    }

    @Test
    fun onlyMissingAnswersAreAskedAgain() {
        configure()
        setupTemplates()
        join("guest-id")
        plan()
        val services = kidsGuard.startPoll(leader, group.id, poll)!!.services.map { it.appointmentId }
        services.forEach { answer(guest, it, AppointmentAnswer.NO) }
        answer(user, services.first(), AppointmentAnswer.YES)
        assertEquals(0, kidsGuard.getPoll(leader, group.id)!!.askable)
        assertEquals(emptyList<Any>(), mails { kidsGuard.askOpen(leader, group.id) })

        every { provider.now() } returns timestamp.plusDays(2)
        assertEquals(1, kidsGuard.getPoll(leader, group.id)!!.askable)
        assertEquals(listOf("asked|1|So., 6. Aug. 2023|So., 6. Aug. 2023|Do., 3. Aug. 2023" to setOf("user")), mails { kidsGuard.askOpen(leader, group.id) })
        assertEquals(0, kidsGuard.getPoll(leader, group.id)!!.askable)
    }

    @Test
    fun pollIsChecked() {
        configure()
        assertThrows<InvalidRequestException> { kidsGuard.startPoll(leader, group.id, poll) }
        plan()
        listOf(poll.copy(until = sunday.minusDays(1)), poll.copy(from = sunday.plusDays(1)), poll.copy(respondUntil = sunday.plusDays(1)), poll.copy(respondUntil = timestamp.toLocalDate().minusDays(2)))
            .forEach { assertThrows<InvalidRequestException>(it.toString()) { kidsGuard.startPoll(leader, group.id, it) } }
        assertThrows<IllegalAccessException> { kidsGuard.startPoll(user, group.id, poll) }
        assertThrows<IllegalAccessException> { kidsGuard.askOpen(user, group.id) }
        assertThrows<IllegalAccessException> { kidsGuard.getPoll(guest, group.id) }
        assertNull(kidsGuard.getPoll(leader, createGroup().id))
    }

    @Test
    fun absentPeopleAreNotAsked() {
        configure()
        setupTemplates()
        join("guest-id")
        val days = plan(1, first)
        val services = days.map { it.services.single().appointmentId }
        val (own, other) = listOf("user", "guest").map { getAuthentication("$it@test.de", "$it-id", true, "group.read", "account.read", "account.write") }
        val absence = absenceGuard.create(own, AbsenceChangeRequest(sunday.minusDays(2), sunday, " Urlaub "))
        absenceGuard.create(other, AbsenceChangeRequest(sunday, sunday.plusWeeks(1)))
        assertEquals(listOf(absence.copy(note = "Urlaub")), absenceGuard.getUpcoming(own))

        assertEquals(listOf(setOf("user")), mails { kidsGuard.startPoll(leader, group.id, poll) }.map { it.second })
        assertEquals(listOf(true, false), kidsGuard.getPoll(user, group.id)!!.services.map { it.ownAbsent })
        fun absent(auth: Authentication) = kidsGuard.getPoll(auth, group.id)!!.services.map { service -> service.answers.filter { it.absent }.map { it.account.firstName } }
        assertEquals(listOf(listOf("guest-id", "user-id"), listOf("guest-id")), absent(leader))
        answer(user, services[0], AppointmentAnswer.YES)
        assertEquals(listOf(emptyList<String>(), emptyList()), absent(guest))
        assertEquals(listOf("guest-id", "user-id"), kidsGuard.getCandidates(leader, group.id, days[0].id, services[0])!!.filter { it.absent }.map { it.account.firstName })

        kidsGuard.addAssignment(leader, group.id, days[0].id, services[0], KidsAssignmentChangeRequest(null, accountId("user-id")))
        assertEquals(listOf(true, false), listOf(leader, user).map { kidsGuard.getDay(it, group.id, days[0].id)!!.services.single().assignments.single().absent })

        answer(user, services[0], AppointmentAnswer.OPEN)
        answer(user, services[1], AppointmentAnswer.NO)
        every { provider.now() } returns timestamp.plusDays(2)
        assertEquals(0, kidsGuard.getPoll(leader, group.id)!!.askable)
        assertEquals(emptyList<Any>(), mails { kidsGuard.askOpen(leader, group.id) })
        assertNull(absenceGuard.delete(other, absence.id))
        assertEquals(absence, absenceGuard.delete(own, absence.id))
        assertEquals(1, kidsGuard.getPoll(leader, group.id)!!.askable)
        assertEquals(listOf(setOf("user")), mails { kidsGuard.askOpen(leader, group.id) }.map { it.second })

        listOf(AbsenceChangeRequest(sunday, sunday.minusDays(1)), AbsenceChangeRequest(sunday.minusDays(30), sunday.minusDays(20)), AbsenceChangeRequest(sunday, sunday, "x".repeat(256)))
            .forEach { assertThrows<InvalidRequestException>(it.toString()) { absenceGuard.create(own, it) } }
    }

    private fun accountId(externalId: String) = accountStorage.findByExternalId(externalId)!!.id

    @Test
    fun peopleAndFreeNamesAreAssigned() {
        val task = responsibilityService.create(actor, ResponsibilityChangeRequest("Basteln"), emptyMap())
        kidsGuard.updateGroup(leader, group.id, KidsGroupChangeRequest(6, 9, null, listOf(task.id)))
        val planned = plan().single()
        val service = planned.services.first().appointmentId
        fun assign(request: KidsAssignmentChangeRequest, auth: Authentication = leader) = kidsGuard.addAssignment(auth, group.id, planned.id, service, request)
        kidsGuard.startPoll(leader, group.id, poll)
        answer(user, service, AppointmentAnswer.YES)
        assertEquals(
            listOf("leader-id" to AppointmentAnswer.OPEN, "user-id" to AppointmentAnswer.YES),
            kidsGuard.getCandidates(leader, group.id, planned.id, service)!!.map { it.account.firstName to it.answer }
        )

        val person = KidsAssignmentChangeRequest(task.id, accountId("user-id"))
        assign(person)
        val result = assign(KidsAssignmentChangeRequest(null, null, " Teenies ", 2))!!
        assertEquals(listOf(listOf("Basteln", "user-id", "", 1), listOf(null, null, "Teenies", 2)), result.assignments.map { listOf(it.responsibility?.name, it.account?.firstName, it.name, it.amount) })
        assertEquals(result.assignments, day(planned.id).services.first().assignments)
        assertEquals("", result.assignments.first().account?.email)
        val polled = kidsGuard.getPoll(user, group.id)!!.services
        assertEquals(listOf(true, false), polled.map { it.ownAssigned })
        assertEquals(listOf(true), polled.first().answers.map { it.assigned })

        val free = KidsAssignmentChangeRequest(null, null, "Kim")
        listOf(person, person.copy(accountId = accountId("guest-id")), person.copy(name = "Kim"), free.copy(name = " "), free.copy(name = "a".repeat(256)), free.copy(amount = 0), free.copy(amount = 100), free.copy(responsibilityId = 0))
            .forEach { assertThrows<InvalidRequestException>(it.toString()) { assign(it) } }
        assertThrows<IllegalAccessException> { assign(free, user) }
        assertThrows<IllegalAccessException> { kidsGuard.getCandidates(user, group.id, planned.id, service) }

        answer(user, service, AppointmentAnswer.NO)
        assertEquals(listOf(true, false), day(planned.id).services.first().assignments.map { it.declined })
        assertNull(kidsGuard.removeAssignment(leader, group.id, planned.id, planned.services[1].appointmentId, result.assignments[0].id))
        assertEquals(listOf("Teenies"), kidsGuard.removeAssignment(leader, group.id, planned.id, service, result.assignments[0].id)!!.assignments.map { it.name })
        responsibilityService.delete(actor, task.id)
    }

    @Test
    fun helpersAnswerAllSundaysWithoutLogin() {
        val task = responsibilityService.create(actor, ResponsibilityChangeRequest("Basteln"), emptyMap())
        kidsGuard.updateGroup(leader, group.id, KidsGroupChangeRequest(6, 9, null, listOf(task.id)))
        listOf("poll.started", "poll.asked", "assignment.notified").forEach {
            templateService.create(actor, typeService.findByKey("kids.$it")!!, NotificationTemplateChangeRequest(it, "de", "\${content.link}", true))
        }
        settingsService.findByKey(SettingsAPI.SETTINGS_URL_SHARE)?.let { settingsService.delete(it.id) }
        settingsService.create(SettingChangeRequest(SettingsAPI.SETTINGS_URL_SHARE, "https://test/external/", ValueType.URL))
        val days = plan(1, first)
        val (today, next) = days.map { it.services.single().appointmentId }
        val link = mails { kidsGuard.startPoll(leader, group.id, poll) }.single { it.second == setOf("user") }.first
        assertTrue(link.contains("https://test/external/kids/"), link)
        val token = link.trim().substringAfterLast("/")
        val open = external.get(token)!!
        assertEquals("Entdecker", open.title)
        assertEquals(listOf(today, next).take(open.services.size), open.services.map { it.appointmentId })
        assertTrue(open.services.all { it.canAnswer && it.answer == AppointmentAnswer.OPEN && !it.assigned })

        val answered = external.answer(token, today, AppointmentAnswer.YES)!!.services.first()
        assertEquals(listOf(AppointmentAnswer.YES, 1, 2), listOf(answered.answer, answered.accepted, answered.needed))
        assertEquals(AppointmentAnswer.YES, kidsGuard.getPoll(user, group.id)!!.services.first().ownAnswer)
        assertEquals(0, external.answer(token, today, AppointmentAnswer.OPEN)!!.services.first().accepted)
        kidsGuard.addAssignment(leader, group.id, days[0].id, today, KidsAssignmentChangeRequest(task.id, accountId("user-id")))
        assertEquals(listOf(true, "Basteln"), external.get(token)!!.services.first().let { listOf(it.assigned, it.task) })
        assertTrue(mails { kidsGuard.notifyAssigned(leader, group.id) }.single().first.contains("/external/kids/"))

        val other = createGroup(request.copy(title = "Schätze"))
        configure(other)
        val foreign = kidsGuard.planDays(leader, other.id, KidsDayPlanRequest(sunday, sunday, listOf(first)))!!.single().services.single().appointmentId
        assertNull(external.answer(token, foreign, AppointmentAnswer.YES))
        assertNull(external.get("unknown"))
        val member = memberService.findByAccount(group, accountStorage.findByExternalId("user-id")!!)!!
        every { provider.now() } returns sunday.plusWeeks(2).atTime(8, 0)
        assertTrue(external.get(token)!!.services.isEmpty())
        memberService.delete(actor, member.id)
        assertNull(external.get(token))
    }

    private fun setupAssignmentTemplates() = listOf("notified", "reminder").forEach {
        val type = typeService.findByKey("kids.assignment.$it")!!
        val content = "#foreach(\$entry in \$content.entries)\${entry.date} \${entry.task};#end"
        templateService.create(actor, type, NotificationTemplateChangeRequest(it, "de", content, true))
    }

    @Test
    fun assignedPeopleGetOneMailAndAReminder() {
        val task = responsibilityService.create(actor, ResponsibilityChangeRequest("Basteln"), emptyMap())
        kidsGuard.updateGroup(leader, group.id, KidsGroupChangeRequest(6, 9, null, listOf(task.id)))
        setupAssignmentTemplates()
        join("guest-id")
        val (day, next) = plan(1, first)
        fun assign(target: KidsDayInfo, externalId: String?, taskId: Long? = null) = kidsGuard.addAssignment(
            leader, group.id, target.id, target.services.single().appointmentId, KidsAssignmentChangeRequest(taskId, externalId?.let { accountId(it) }, if (externalId == null) "Kim" else "")
        )!!
        kidsGuard.startPoll(leader, group.id, poll)
        assign(day, "user-id", task.id)
        assign(next, "user-id")
        assign(day, "leader-id")
        assertEquals(listOf(false, true, true), assign(day, null).assignments.map { it.notified })
        assign(next, "guest-id")
        answer(guest, next.services.single().appointmentId, AppointmentAnswer.NO)
        assertEquals(listOf(1, 0), listOf(leader, user).map { kidsGuard.getPoll(it, group.id)!!.unnotified })
        assertThrows<IllegalAccessException> { kidsGuard.notifyAssigned(user, group.id) }

        assertEquals(
            listOf("notified|So., 6. Aug. 2023, 09:30 – 10:50 Basteln;So., 13. Aug. 2023, 09:30 – 10:50 ;" to setOf("user")),
            mails { assertEquals(0, kidsGuard.notifyAssigned(leader, group.id)!!.unnotified) }
        )
        assertEquals(emptyList<Any>(), mails { kidsGuard.notifyAssigned(leader, group.id) })

        val system = accountService.getSystemAccount()
        every { provider.now() } returns sunday.minusDays(2).atTime(6, 30)
        assertEquals(emptyList<Any>(), mails { assignmentMailService.remind(system) })
        every { provider.now() } returns sunday.minusDays(2).atTime(7, 30)
        assign(day, "guest-id")
        val reminded = mails { assignmentMailService.remind(system) }
        assertEquals(listOf("guest", "leader", "user"), reminded.flatMap { it.second }.sorted())
        assertEquals(1, reminded.count { it.first == "reminder|So., 6. Aug. 2023, 09:30 – 10:50 Basteln;" })
        assertEquals(emptyList<Any>(), mails { assignmentMailService.remind(system) })
        assertEquals(0, kidsGuard.getPoll(leader, group.id)!!.unnotified)

        kidsGuard.setCanceled(leader, group.id, next.id, true)
        every { provider.now() } returns sunday.plusDays(5).atTime(8, 0)
        assertEquals(emptyList<Any>(), mails { assignmentMailService.remind(system) })
    }

    @Test
    fun staffingCoversAllAgeGroups() {
        configure()
        val young = createGroup(request.copy(title = "Schätze")).also { configure(it, 3, 5) }
        val planned = plan(5, first).first()
        val other = kidsGuard.planDays(leader, young.id, KidsDayPlanRequest(sunday, sunday, listOf(second)))!!.single()
        val service = planned.services.single().appointmentId
        join("guest-id")
        kidsGuard.startPoll(leader, group.id, poll)
        listOf(user, guest).forEach { answer(it, service, AppointmentAnswer.YES) }
        listOf(KidsAssignmentChangeRequest(null, accountId("user-id")), KidsAssignmentChangeRequest(null, accountId("leader-id")), KidsAssignmentChangeRequest(null, null, "Teenies", 3))
            .forEach { kidsGuard.addAssignment(leader, group.id, planned.id, service, it) }
        answer(leader, service, AppointmentAnswer.NO)

        val staffing = kidsGuard.getStaffing(user)
        assertEquals(listOf(group.id, young.id, group.id, group.id), staffing.map { it.groupId })
        assertEquals(listOf(2, 4, 1), staffing.first().let { listOf(it.needed, it.assigned, it.available) })
        assertEquals(listOf(other.id, 3L, 0L, 0L), staffing[1].let { listOf(it.dayId, it.needed?.toLong(), it.assigned.toLong(), it.available.toLong()) })

        kidsGuard.setCanceled(leader, young.id, other.id, true)
        assertEquals(AppointmentStatus.CANCELED, kidsGuard.getStaffing(user)[1].status)
        memberService.findByAccount(group, accountStorage.findByExternalId("guest-id")!!)!!.let { memberService.delete(actor, it.id) }
        assertEquals(emptyList<Any>(), kidsGuard.getStaffing(guest))
    }

    @Test
    fun assignmentsEndWithTheMembership() {
        configure()
        val planned = plan().single()
        val (first, second) = planned.services.map { it.appointmentId }
        val user = KidsAssignmentChangeRequest(null, accountId("user-id"))
        listOf(first, second).forEach { kidsGuard.addAssignment(leader, group.id, planned.id, it, user) }
        kidsGuard.addAssignment(leader, group.id, planned.id, second, KidsAssignmentChangeRequest(null, null, "Kim"))
        assertThrows<InvalidRequestException> { kidsGuard.deleteDay(leader, group.id, planned.id) }

        every { provider.now() } returns sunday.atTime(8, 0)
        memberService.findByAccount(group, accountStorage.findByExternalId("user-id")!!)!!.let { memberService.delete(actor, it.id) }
        assertEquals(listOf(listOf("user-id"), listOf(null)), kidsGuard.getDay(leader, group.id, planned.id)!!.services.map { service -> service.assignments.map { it.account?.firstName } })

        kidsGuard.cancelService(leader, group.id, planned.id, second)
        assertThrows<InvalidRequestException> { kidsGuard.addAssignment(leader, group.id, planned.id, second, KidsAssignmentChangeRequest(null, null, "Kim")) }
        guard.delete(leader, group.id)
    }

    @Test
    fun daysHaveTheirOwnLinks() {
        configure()
        val (day, next) = plan(1)
        fun link(title: String) = ReferenceChangeRequest(title, "https://example.com/$title", "Material", "")
        val (plan, song) = listOf("plan", "song").map { kidsGuard.addReference(leader, group.id, day.id, link(it))!! }
        assertEquals(listOf(song, plan), kidsGuard.sortReferences(leader, group.id, day.id, listOf(song.id, plan.id)))
        assertEquals(listOf(song, plan), day(day.id).references)
        assertEquals(emptyList<Any>(), day(next.id).references)
        assertThrows<InvalidRequestException> { kidsGuard.sortReferences(leader, group.id, day.id, listOf(song.id)) }
        assertThrows<IllegalAccessException> { kidsGuard.addReference(user, group.id, day.id, link("x")) }
        assertNull(kidsGuard.updateReference(leader, group.id, next.id, plan.id, link("x")))
        assertEquals("new", kidsGuard.updateReference(leader, group.id, day.id, plan.id, link("new"))!!.title)
        kidsGuard.removeReference(leader, group.id, day.id, song.id)
        assertEquals(listOf("new"), day(day.id).references.map { it.title })
        assertNull(referenceService.get(song.id))
    }

    @Test
    fun nothingIsLeftAfterDeleting() {
        configure()
        val (day, next, asked) = plan(2)
        val links = listOf(day, next).map { kidsGuard.addReference(leader, group.id, it.id, ReferenceChangeRequest("plan", "https://example.com"))!!.id }
        kidsGuard.deleteDay(leader, group.id, day.id)
        assertNull(kidsGuard.getDay(leader, group.id, day.id))
        assertNull(appointmentService.get(day.services.first().appointmentId))
        assertEquals(listOf(true, false), links.map { referenceService.get(it) == null })

        appointmentService.invite(actor, appointmentService.get(asked.services.first().appointmentId)!!, setOf(actor.id))
        assertThrows<InvalidRequestException> { kidsGuard.deleteDay(leader, group.id, asked.id) }

        guard.delete(leader, group.id)
        assertNull(referenceService.get(links[1]))
        assertNull(appointmentService.get(next.services.first().appointmentId))
    }
}
