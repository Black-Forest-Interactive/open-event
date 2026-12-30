package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.assignment.GroupAssignmentService
import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.notification.NotificationTemplateCrudService
import de.sambalmueslie.openevent.core.platform.notification.NotificationTypeCrudService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTemplateChangeRequest
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.external.appointment.ExternalAppointmentService
import de.sambalmueslie.openevent.gateway.portal.group.GroupAppointmentGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupAppointmentInfo
import de.sambalmueslie.openevent.gateway.portal.group.GroupTaskGuardService
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDateTime

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class GroupTaskTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var responsibilityService: ResponsibilityCrudService

    @Inject
    lateinit var assignmentService: GroupAssignmentService

    @Inject
    lateinit var appointmentGuard: GroupAppointmentGuardService

    @Inject
    lateinit var guard: GroupTaskGuardService

    @Inject
    lateinit var external: ExternalAppointmentService

    @Inject
    lateinit var appointmentService: AppointmentCrudService

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var typeService: NotificationTypeCrudService

    @Inject
    lateinit var templateService: NotificationTemplateCrudService

    @Inject
    lateinit var menuGuard: MenuGuardService

    private val mailSender = mockk<MailSender>(relaxed = true)

    @MockBean(MailSender::class)
    fun mailSender() = mailSender

    private val leader = getAuthentication("task-leader@test.de", "task-leader", true, "group.read")
    private val member = getAuthentication("task-member@test.de", "task-member", true, "group.read")
    private val reader = getAuthentication("task-reader@test.de", "task-reader", true, "group.read")
    private val guest = getAuthentication("task-guest@test.de", "task-guest", true)

    private lateinit var actor: Account
    private lateinit var leaderAccount: Account
    private lateinit var memberAccount: Account
    private lateinit var group: Group
    private lateinit var singer: Member
    private lateinit var player: Member
    private var bass = 0L
    private var vocals = 0L
    private var guitar = 0L

    @BeforeEach
    fun setup() {
        actor = createAccount("task-actor")
        leaderAccount = createAccount("task-leader")
        val setup = AccountTestData.setupRequest(AccountTestData.accountRequest(name = "task-member", externalId = "task-member"), AccountTestData.profileRequest(email = "task-member@test.de"))
        memberAccount = accountStorage.get(accountService.setup(accountService.getSystemAccount(), setup).id)!!
        listOf("task-reader", "task-guest").forEach { createAccount(it) }
        group = createGroup(GroupType.TEAM)
        singer = memberService.findByAccount(group, leaderAccount)!!
        player = join(memberAccount)
        bass = createTask("Bass")
        vocals = createTask("Gesang")
        guitar = createTask("Gitarre")
        play(singer, vocals)
    }

    private fun createAccount(externalId: String) =
        accountStorage.findByExternalId(externalId) ?: accountStorage.create(AccountTestData.accountRequest(name = externalId, externalId = externalId))

    private fun createGroup(type: GroupType): Group {
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        val result = groupService.create(actor, GroupChangeRequest(type, "Band", "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        memberService.create(actor, result, leaderAccount, MemberChangeRequest(MemberRole.LEADER, MemberStatus.ACTIVE, "", false, false, null))
        memberService.findByAccount(result, actor)?.let { memberService.delete(actor, it.id) }
        return result
    }

    private fun join(account: Account) = memberService.create(actor, group, account, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null))
    private fun createTask(name: String) = responsibilityService.create(actor, ResponsibilityChangeRequest(name)).id
    private fun play(member: Member, vararg ids: Long) = memberService.setResponsibilities(leaderAccount, group, member.id, ids.toSet())
    private fun setTasks(vararg tasks: Pair<Long, Int>) = guard.setTasks(leader, group.id, tasks.map { GroupTask(it.first, it.second) })!!

    private fun request(type: GroupAppointmentType = GroupAppointmentType.SERVICE, allMembers: Boolean = true, accountIds: Set<Long> = emptySet()): GroupAppointmentChangeRequest {
        val start = LocalDateTime.of(2023, 8, 6, 11, 15)
        return GroupAppointmentChangeRequest(AppointmentChangeRequest("Gottesdienst", "", start, start.plusMinutes(90), "", null, null, true, false, AppointmentReminder.NONE), allMembers, accountIds, null, type)
    }

    private fun create(request: GroupAppointmentChangeRequest = request()) = appointmentGuard.create(leader, group.id, request)!!
    private fun load(id: Long) = appointmentGuard.getAppointments(leader, group.id)!!.single { it.id == id }
    private fun assign(auth: Authentication, id: Long, accountId: Long, ids: Set<Long>) = appointmentGuard.assign(auth, group.id, id, listOf(GroupAssignmentChangeRequest(accountId, ids)))
    private fun GroupAppointmentInfo.lineup() = tasks.associate { task -> task.responsibility.name to task.people.map { it.account.id } }
    private fun GroupAppointmentInfo.open() = unassigned.map { it.account.id }

    @Test
    fun tasksAreManagedByTheLeaders() {
        assertEquals(listOf("Gesang" to 2, "Bass" to 1), setTasks(vocals to 2, bass to 1).map { it.responsibility.name to it.needed })
        assertEquals(listOf("Bass", "Gesang"), setTasks(bass to 1, vocals to 1).map { it.responsibility.name })
        assertEquals(2, guard.getTasks(member, group.id)!!.size)
        assertThrows<IllegalAccessException> { guard.setTasks(member, group.id, emptyList()) }
        assertThrows<IllegalAccessException> { guard.getTasks(reader, group.id) }
        assertNull(guard.getTasks(guest, group.id))
        listOf(arrayOf(bass to 0), arrayOf(bass to 100), arrayOf(bass to 1, bass to 1), arrayOf(-1L to 1)).forEach { tasks -> assertThrows<InvalidRequestException> { setTasks(*tasks) } }
        assertEquals(2, guard.getTasks(leader, group.id)!!.size)
        val home = createGroup(GroupType.HOME)
        assertThrows<InvalidRequestException> { guard.setTasks(leader, home.id, emptyList()) }
        assertThrows<InvalidRequestException> { appointmentGuard.create(leader, home.id, request()) }
    }

    @Test
    fun membersWithOneMatchingTaskAreAssigned() {
        setTasks(vocals to 2, bass to 1)
        play(player, bass, vocals, guitar)
        val created = create()
        assertEquals(mapOf("Gesang" to listOf(leaderAccount.id), "Bass" to emptyList()), created.lineup())
        assertEquals(listOf(memberAccount.id), created.open())

        play(player, bass, guitar)
        assertEquals(listOf(memberAccount.id), load(created.id).lineup()["Bass"])
        val third = createAccount("task-third")
        join(third)
        assertEquals(listOf(third.id), load(created.id).open())

        assertEquals(emptyMap<String, Any>(), create(request(GroupAppointmentType.REHEARSAL)).lineup())
    }

    @Test
    fun onlyAcceptedPeopleCount() {
        setTasks(vocals to 1, bass to 1)
        play(player, bass)
        val id = create().id
        fun confirmed() = load(id).tasks.associate { it.responsibility.name to it.confirmed }
        assertEquals(mapOf("Gesang" to 0, "Bass" to 0), confirmed())
        appointmentGuard.answer(member, group.id, id, AppointmentAnswerRequest(AppointmentAnswer.MAYBE, null))
        assertEquals(0, confirmed()["Bass"])
        val own = appointmentGuard.answer(member, group.id, id, AppointmentAnswerRequest(AppointmentAnswer.YES, null))!!
        assertEquals(1, confirmed()["Bass"])
        assertEquals(listOf(AppointmentAnswer.OPEN, AppointmentAnswer.YES), own.tasks.map { it.people.single().answer })
        assertTrue(own.unassigned.isEmpty() && own.tasks.all { task -> task.people.all { it.account.email.isEmpty() } })
    }

    @Test
    fun leadersChooseTheTasks() {
        setTasks(vocals to 1, bass to 1)
        play(player, bass, vocals)
        val id = create().id
        val both = assign(leader, id, memberAccount.id, setOf(bass, vocals))!!
        assertEquals(mapOf("Gesang" to setOf(leaderAccount.id, memberAccount.id), "Bass" to setOf(memberAccount.id)), both.lineup().mapValues { it.value.toSet() })
        assertEquals(listOf(leaderAccount.id), assign(leader, id, memberAccount.id, setOf(bass))!!.lineup()["Gesang"])
        assertEquals(listOf(leaderAccount.id), assign(leader, id, leaderAccount.id, emptySet())!!.open())
        assertEquals(listOf(leaderAccount.id), appointmentGuard.update(leader, group.id, id, request())!!.open())

        assertThrows<IllegalAccessException> { assign(member, id, memberAccount.id, setOf(bass)) }
        assertThrows<InvalidRequestException> { assign(leader, id, memberAccount.id, setOf(guitar)) }
        assertThrows<InvalidRequestException> { assign(leader, id, actor.id, setOf(bass)) }
        val rehearsal = create(request(GroupAppointmentType.REHEARSAL)).id
        assertThrows<InvalidRequestException> { assign(leader, rehearsal, memberAccount.id, setOf(bass)) }
        val twice = listOf(GroupAssignmentChangeRequest(memberAccount.id, setOf(bass)), GroupAssignmentChangeRequest(memberAccount.id, emptySet()))
        assertThrows<InvalidRequestException> { appointmentGuard.assign(leader, group.id, id, twice) }
        appointmentGuard.cancel(leader, group.id, id)
        assertThrows<InvalidRequestException> { assign(leader, id, memberAccount.id, setOf(bass)) }
    }

    private fun mails(action: () -> Unit): List<List<String>> {
        val mails = mutableListOf<Mail>()
        val recipients = mutableListOf<List<MailParticipant>>()
        clearMocks(mailSender)
        every { mailSender.send(capture(mails), capture(recipients), any(), any()) } returns Unit
        action()
        return mails.zip(recipients).map { (mail, to) -> listOf(mail.subject, to.single().address.substringBefore("@")) + mail.plainText!!.split("|") }
    }

    @Test
    fun everybodyIsInformedAboutTheOwnTasks() {
        listOf("invited", "assigned").forEach {
            templateService.create(actor, typeService.findByKey("group.appointment.$it")!!, NotificationTemplateChangeRequest(it, "de", "\${content.tasks}|\${content.link}", true))
        }
        val address = accountService.getInfo(memberAccount).email.substringBefore("@")
        setTasks(vocals to 1, bass to 1)
        play(player, bass)
        var id = 0L
        val invited = mails { id = create().id }.single()
        assertEquals(listOf("invited", address, "Bass"), invited.take(3))
        val token = invited[3].trim().substringAfterLast("/appointment/")
        assertEquals(listOf("Bass"), external.get(token)!!.tasks)

        assertEquals(listOf("assigned", address, "Gesang, Bass"), mails { assign(leader, id, memberAccount.id, setOf(bass, vocals)) }.single().take(3))
        assertTrue(mails { assign(leader, id, memberAccount.id, setOf(vocals, bass)) }.isEmpty())
        assertTrue(mails { assign(leader, id, leaderAccount.id, emptySet()) }.isEmpty())
        assertEquals(listOf("assigned", address, ""), mails { assign(leader, id, memberAccount.id, emptySet()) }.single().take(3))
        assign(leader, id, memberAccount.id, setOf(bass))
        external.answer(token, AppointmentAnswer.NO)
        assertEquals(AppointmentAnswer.NO, load(id).tasks.last().people.single().answer)
        assertTrue(mails { assign(leader, id, memberAccount.id, emptySet()) }.isEmpty())
        assertEquals(1, mails { assign(leader, id, memberAccount.id, setOf(bass)) }.size)
    }

    @Test
    fun linksWorkOnlyForTheOwnInvitation() {
        val id = create().id
        val appointment = appointmentService.get(id)!!
        val token = appointmentService.getTokens(appointment).getValue(memberAccount.id)
        val info = external.get(token)!!
        assertEquals(listOf("Gottesdienst", "Band", AppointmentAnswer.OPEN, true), listOf(info.title, info.groupTitle, info.answer, info.canAnswer))
        assertEquals(AppointmentAnswer.YES, external.answer(token, AppointmentAnswer.YES)!!.answer)
        assertEquals(listOf(1, AppointmentAnswer.OPEN), load(id).let { listOf(it.yes, it.ownAnswer) })
        assertNull(external.get("unknown"))
        assertNull(external.answer("unknown", AppointmentAnswer.YES))
        val strict = request().let { it.copy(appointment = it.appointment.copy(maybeAllowed = false)) }
        appointmentGuard.update(leader, group.id, id, strict)
        assertThrows<InvalidRequestException> { external.answer(token, AppointmentAnswer.MAYBE) }
        appointmentGuard.cancel(leader, group.id, id)
        assertEquals(listOf(AppointmentStatus.CANCELED, false), external.get(token)!!.let { listOf(it.status, it.canAnswer) })
        assertThrows<InvalidRequestException> { external.answer(token, AppointmentAnswer.NO) }

        val other = create().id
        val next = appointmentService.getTokens(appointmentService.get(other)!!).getValue(memberAccount.id)
        memberService.delete(actor, player.id)
        assertNull(external.get(next))
    }

    @Test
    fun assignmentsFollowTasksTypeAndMembers() {
        play(player, bass)
        val id = create().id
        assertTrue(load(id).tasks.isEmpty() && load(id).unassigned.isEmpty())
        setTasks(vocals to 1, bass to 1)
        assertEquals(mapOf("Gesang" to listOf(leaderAccount.id), "Bass" to listOf(memberAccount.id)), load(id).lineup())
        setTasks(bass to 1)
        assertEquals(1, assignmentService.get(setOf(id))[id]!!.size)

        val selected = request(allMembers = false, accountIds = setOf(leaderAccount.id))
        assertEquals(mapOf("Bass" to emptyList<Long>()), appointmentGuard.update(leader, group.id, id, selected)!!.lineup())
        assertNull(assignmentService.get(setOf(id))[id])
        assertEquals(listOf(memberAccount.id), appointmentGuard.update(leader, group.id, id, request())!!.lineup()["Bass"])
        memberService.delete(actor, player.id)
        assertNull(assignmentService.get(setOf(id))[id])

        val rehearsal = create(request(GroupAppointmentType.REHEARSAL)).id
        setTasks(vocals to 1)
        assertNull(assignmentService.get(setOf(rehearsal))[rehearsal])
        assertEquals(listOf(leaderAccount.id), appointmentGuard.update(leader, group.id, rehearsal, request())!!.lineup()["Gesang"])
        groupService.delete(actor, group.id)
        assertNull(assignmentService.get(setOf(rehearsal))[rehearsal])
    }

    @Test
    fun lineupsShowServicesAndRehearsalsOfOwnTeams() {
        fun teams(auth: Authentication) = appointmentGuard.getLineups(auth)
        fun menu(auth: Authentication) = menuGuard.get(auth).groups.flatMap { it.items }.map { it.key }.filter { it == "lineup" }
        create(request(GroupAppointmentType.GENERAL))
        assertTrue(teams(leader).isEmpty() && menu(leader).isEmpty())

        val service = create().id
        setTasks(vocals to 1)
        val rehearsal = create(request(GroupAppointmentType.REHEARSAL, false, setOf(leaderAccount.id))).id
        val own = teams(leader).single()
        assertEquals(listOf(group.id, "Band", 2, true, true), listOf(own.groupId, own.title, own.memberCount, own.canManage, own.canMail))
        assertEquals(listOf(leaderAccount.id to ""), own.leaders.map { it.id to it.email })
        assertEquals(setOf(service, rehearsal), own.appointments.map { it.id }.toSet())
        assertEquals(listOf("Gesang"), own.appointments.single { it.id == service }.tasks.map { it.responsibility.name })

        val other = teams(member).single()
        assertEquals(listOf(false, false, listOf(service)), listOf(other.canManage, other.canMail, other.appointments.map { it.id }))
        assertTrue(teams(reader).isEmpty() && teams(guest).isEmpty())
        assertEquals(listOf(listOf("lineup"), listOf("lineup"), emptyList()), listOf(leader, member, reader).map { menu(it) })

        memberService.delete(actor, player.id)
        assertTrue(teams(member).isEmpty())
    }
}
