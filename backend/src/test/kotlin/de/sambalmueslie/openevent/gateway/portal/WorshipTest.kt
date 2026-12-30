package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.service.WorshipMailService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipMenuPermissionProvider
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPersonChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipRecipient
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipSettings
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.api.SongChangeRequest
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItemChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.external.appointment.ExternalAppointmentService
import de.sambalmueslie.openevent.gateway.portal.group.GroupAppointmentGuardService
import de.sambalmueslie.openevent.gateway.portal.song.SongGuardService
import de.sambalmueslie.openevent.gateway.portal.worship.WorshipGuardService
import de.sambalmueslie.openevent.gateway.portal.worship.WorshipInfo
import de.sambalmueslie.openevent.infrastructure.mail.api.Mail
import de.sambalmueslie.openevent.infrastructure.mail.api.MailParticipant
import de.sambalmueslie.openevent.infrastructure.mail.api.MailSender
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.AccountTestData
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import org.apache.poi.ss.usermodel.DataFormatter
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class WorshipTest : TimeBasedTest() {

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
    lateinit var siteGuard: SiteGuardService

    @Inject
    lateinit var songService: SongService

    @Inject
    lateinit var songGuard: SongGuardService

    @Inject
    lateinit var appointmentGuard: GroupAppointmentGuardService

    @Inject
    lateinit var mailService: WorshipMailService

    @Inject
    lateinit var external: ExternalAppointmentService

    @Inject
    lateinit var appointmentService: AppointmentCrudService

    @Inject
    lateinit var moduleService: ModuleService

    @Inject
    lateinit var guard: WorshipGuardService

    @Inject
    lateinit var menuProvider: WorshipMenuPermissionProvider

    private val sent = mutableListOf<Pair<Mail, List<MailParticipant>>>()
    private val mailSender = mockk<MailSender>()

    @MockBean(MailSender::class)
    fun mailSender(): MailSender = mailSender

    private val manager = auth("worship-manager")
    private val reader = auth("worship-reader")
    private val leader = auth("worship-leader")
    private val member = auth("worship-member")
    private val speaker = auth("worship-speaker")
    private val guest = auth("worship-guest")
    private val admin = getAuthentication("worship-admin@test.de", "worship-admin", true, "site.admin")

    private lateinit var actor: Account
    private lateinit var site: Site
    private lateinit var band: Group
    private lateinit var morning: Song
    private lateinit var evening: Song
    private val start = LocalDateTime.of(2023, 8, 6, 9, 30)

    private fun auth(name: String) = getAuthentication("$name@test.de", name, true)

    @BeforeEach
    fun setup() {
        clearMocks(mailSender)
        every { mailSender.send(any(), any<List<MailParticipant>>(), any(), any<Boolean>()) } answers { sent.add(firstArg<Mail>() to secondArg()) }
        listOf("manager", "reader", "leader", "member", "speaker", "guest", "admin").forEach { createAccount("worship-$it") }
        actor = createAccount("worship-actor")
        site = siteService.create(actor, SiteTestData.createRequest())
        permit("worship-manager", "service.manage", "song.read")
        permit("worship-reader", "service.read")
        permit("worship-leader", "song.read")
        band = createTeam("Band")
        join(band, "worship-leader", MemberRole.LEADER)
        join(band, "worship-member", MemberRole.MEMBER)
        join(createTeam("Predigt"), "worship-speaker", MemberRole.MEMBER)
        morning = songService.create(site, SongChangeRequest("Morgenlied", "Anna", "G", "4/4", 72, 5))
        evening = songService.create(site, SongChangeRequest("Abendlied", "Bert"))
    }

    @AfterEach
    fun reset() {
        moduleService.getAll().forEach { moduleService.setEnabled(it.key, true) }
        every { provider.now() } returns timestamp
    }

    private fun createAccount(externalId: String) =
        accountStorage.findByExternalId(externalId) ?: accountStorage.create(AccountTestData.accountRequest(name = externalId, externalId = externalId))

    private fun permit(name: String, vararg roles: String) =
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest(name, "", roles.toSet())), createAccount(name))

    private fun createTeam(title: String): Group {
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        val group = groupService.create(actor, GroupChangeRequest(GroupType.TEAM, title, "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        groupService.assign(group, site, false)
        return group
    }

    private fun join(group: Group, name: String, role: MemberRole) =
        memberService.create(actor, group, createAccount(name), MemberChangeRequest(role, MemberStatus.ACTIVE, "", false, false, null))

    private val people = listOf(WorshipPersonChangeRequest(task = "Moderation", name = "Mona"), WorshipPersonChangeRequest(task = "Predigt"), WorshipPersonChangeRequest(task = "Band"))

    private fun create(at: LocalDateTime = start, copyFrom: Long? = null, team: List<WorshipPersonChangeRequest> = people) =
        guard.create(manager, site.id, WorshipChangeRequest("Gottesdienst", at, "Propheten", "Taufe", "Mission", if (copyFrom == null) team else emptyList(), copyFrom))!!

    private fun link(serviceId: Long, type: GroupAppointmentType = GroupAppointmentType.SERVICE) = GroupAppointmentChangeRequest(
        AppointmentChangeRequest("Einsatz", "", start.minusHours(1), start.plusHours(2), "", null, null, true, false, AppointmentReminder.NONE), true, emptySet(), null, type, serviceId
    )

    private fun add(id: Long, request: ProgramItemChangeRequest, auth: Authentication = manager) = guard.addItem(auth, id, request)!!
    private fun song(song: Song) = ProgramItemChangeRequest(song.id)
    private fun point(title: String, minutes: Int? = null, personId: Long? = null) = ProgramItemChangeRequest(title = title, minutes = minutes, personId = personId)
    private fun preparation(title: String, hour: Int, minute: Int) = ProgramItemChangeRequest(title = title, start = LocalTime.of(hour, minute), minutes = 3)
    private fun WorshipInfo.titles() = items.map { it.title }
    private fun WorshipInfo.times() = items.map { it.time.toString() }

    private fun createPlan(): WorshipInfo {
        val created = create()
        val (host, speaker, _) = created.people.map { it.id }
        add(created.id, song(morning))
        add(created.id, preparation("Türen auf", 9, 20))
        add(created.id, point("Begrüßung", 3, host).copy(technique = "PP"))
        add(created.id, point("Predigt", 28, speaker))
        add(created.id, song(evening).copy(key = " Es ", who = "Alle"))
        return add(created.id, preparation("Soundcheck", 7, 50))
    }

    @Test
    fun timesFollowTheMinutes() {
        val plan = createPlan()
        assertEquals(listOf("Soundcheck", "Türen auf", "Morgenlied", "Begrüßung", "Predigt", "Abendlied"), plan.titles())
        assertEquals(listOf("07:50", "09:20", "09:30", "09:35", "09:38", "10:06"), plan.times())
        assertEquals(listOf(null, null, 5, 3, 28, null), plan.items.map { it.minutes })
        assertEquals(listOf("", "", "", "Mona", "Predigt", "Alle"), plan.items.map { it.who })
        assertEquals(Pair(36, start.plusMinutes(36)), Pair(plan.minutes, plan.finish))
        assertEquals(listOf("G", "Es"), plan.items.mapNotNull { it.key })

        val ids = plan.items.filter { !it.preparation }.map { it.id }
        val sorted = guard.sortItems(manager, plan.id, listOf(ids[1], ids[0], ids[2], ids[3]))!!
        assertEquals(listOf("09:30", "09:33", "09:38", "10:06"), sorted.times().drop(2))
        assertThrows<InvalidRequestException> { guard.sortItems(manager, plan.id, plan.items.map { it.id }) }
        assertThrows<InvalidRequestException> { guard.sortItems(manager, plan.id, ids.drop(1)) }
        assertEquals(5, guard.removeItem(manager, plan.id, ids[2])!!.items.size)
        assertNull(guard.removeItem(manager, plan.id, ids[2]))
        assertEquals(5, guard.updateItem(manager, plan.id, ids[3], song(morning))!!.items.last().minutes)
        assertNull(guard.updateItem(manager, plan.id, ids[3], song(morning))!!.items.last().minutes)
    }

    @Test
    fun peopleAreUsedInThePlan() {
        val plan = createPlan()
        val changed = plan.people.map { WorshipPersonChangeRequest(it.id, it.task, name = if (it.task == "Moderation") "Tina" else "") }
        val account = createAccount("worship-speaker")
        assertNull(guard.get(speaker, plan.id))
        assertEquals(listOf(account.id), guard.getAccounts(manager, site.id)!!.filter { it.name == "worship-speaker" }.map { it.id })
        val request = WorshipChangeRequest("Gottesdienst", start, people = listOf(changed[0], changed[1].copy(accountId = account.id, name = "ignoriert")))
        val updated = guard.update(manager, plan.id, request)!!
        assertEquals(listOf("Moderation" to "Tina", "Predigt" to updated.items[4].who), updated.people.map { it.task to it.name })
        assertEquals("Tina", updated.items[3].who)
        assertTrue(updated.items[4].who.isNotEmpty() && updated.items[4].who != "ignoriert")
        val seen = guard.get(speaker, plan.id)!!
        assertFalse(seen.canManage || seen.canEditSongs)
        assertEquals(listOf(plan.id), guard.getAll(speaker, null).map { it.id })

        listOf(
            request.copy(title = " "),
            request.copy(theme = "x".repeat(256)),
            request.copy(people = listOf(WorshipPersonChangeRequest(task = " "))),
            request.copy(people = listOf(WorshipPersonChangeRequest(-1, "Predigt"))),
            request.copy(people = listOf(WorshipPersonChangeRequest(task = "Predigt", accountId = createAccount("worship-guest").id))),
        ).forEach { assertThrows<InvalidRequestException> { guard.update(manager, plan.id, it) } }
    }

    @Test
    fun menuIsShownToEverybodyInvolved() {
        fun permissions(name: String) = menuProvider.getPermissions(createAccount(name))
        assertEquals(setOf("service.manage"), permissions("worship-manager"))
        assertEquals(setOf("service.read"), permissions("worship-reader"))
        assertTrue(permissions("worship-speaker").isEmpty())
        val team = listOf(WorshipPersonChangeRequest(task = "Predigt", accountId = createAccount("worship-speaker").id))
        create(LocalDateTime.of(2023, 7, 23, 9, 30), team = team)
        assertTrue(permissions("worship-speaker").isEmpty())
        val plan = create(team = team)
        assertEquals(setOf("service.read"), permissions("worship-speaker"))
        guard.cancel(manager, plan.id)
        assertTrue(permissions("worship-speaker").isEmpty())
    }

    @Test
    fun invalidItemsAreRejected() {
        val other = create().people.first().id
        val id = create().id
        val foreign = songService.create(siteService.create(actor, SiteTestData.createRequest(name = "other")), SongChangeRequest("Fremd", "Clara"))
        listOf(
            point(" "), point("x".repeat(256)), point("X", -1), point("X", 601), point("X", personId = other), point("X").copy(technique = "x".repeat(256)),
            song(foreign), ProgramItemChangeRequest(-1), song(morning).copy(start = LocalTime.of(8, 0))
        ).forEach { request -> assertThrows<InvalidRequestException> { add(id, request) } }
        assertTrue(guard.get(manager, id)!!.items.isEmpty())
    }

    @Test
    fun bandLeadersOnlyChangeSongs() {
        val plan = createPlan()
        assertNull(guard.get(leader, plan.id))
        assertEquals(listOf(plan.id), appointmentGuard.getServices(leader, band.id)!!.map { it.id })
        assertThrows<IllegalAccessException> { appointmentGuard.getServices(member, band.id) }
        val appointment = appointmentGuard.create(leader, band.id, link(plan.id))!!
        assertEquals(Pair(plan.id, 2), Pair(appointment.service?.id, appointment.songs))

        val seen = guard.get(leader, plan.id)!!
        assertEquals(listOf(false, true, true), listOf(seen.canManage, seen.canEditSongs, seen.canSelectSongs))
        assertEquals(listOf("Band"), seen.teams.map { it.title })
        val ids = plan.items.filter { !it.preparation }.map { it.id }
        val added = add(plan.id, song(evening), leader).items.last().id
        assertEquals("Abendlied", guard.sortItems(leader, plan.id, listOf(added) + ids)!!.items[2].title)
        guard.updateItem(leader, plan.id, added, song(evening).copy(key = "A", minutes = 4))
        assertThrows<IllegalAccessException> { guard.sortItems(leader, plan.id, listOf(ids[0], ids[2], ids[1], ids[3], added)) }
        assertThrows<IllegalAccessException> { add(plan.id, point("Gebet"), leader) }
        assertThrows<IllegalAccessException> { guard.updateItem(leader, plan.id, ids[1], song(evening)) }
        assertThrows<IllegalAccessException> { guard.updateItem(leader, plan.id, added, point("Gebet")) }
        assertThrows<IllegalAccessException> { guard.removeItem(leader, plan.id, ids[1]) }
        assertThrows<IllegalAccessException> { guard.update(leader, plan.id, WorshipChangeRequest("X", start)) }
        assertNotNull(guard.removeItem(leader, plan.id, added))

        listOf(member, reader).forEach { auth ->
            assertFalse(guard.get(auth, plan.id)!!.canEditSongs)
            assertThrows<IllegalAccessException> { add(plan.id, song(morning), auth) }
            assertEquals(listOf(plan.id), guard.getAll(auth, null).map { it.id })
        }
        assertNull(guard.get(guest, plan.id))
        assertTrue(guard.getAll(guest, null).isEmpty())
        appointmentGuard.cancel(leader, band.id, appointment.id)
        assertNull(guard.get(member, plan.id))
    }

    @Test
    fun appointmentsAreLinkedToServicesOfTheSite() {
        val plan = create()
        val id = appointmentGuard.create(leader, band.id, link(plan.id))!!.id
        assertNull(appointmentGuard.update(leader, band.id, id, link(plan.id, GroupAppointmentType.REHEARSAL))!!.service)
        val other = siteService.create(actor, SiteTestData.createRequest(name = "other"))
        permissionSetService.assign(siteService.createPermissionSet(actor, other, PermissionSetChangeRequest("x", "", setOf("service.manage"))), createAccount("worship-manager"))
        val foreign = guard.create(manager, other.id, WorshipChangeRequest("Fremd", start))!!
        assertThrows<InvalidRequestException> { appointmentGuard.update(leader, band.id, id, link(foreign.id)) }
        assertThrows<InvalidRequestException> { guard.create(manager, site.id, WorshipChangeRequest("Kopie", start, copyFrom = foreign.id)) }
        guard.cancel(manager, plan.id)
        assertThrows<InvalidRequestException> { appointmentGuard.update(leader, band.id, id, link(plan.id)) }
        assertThrows<InvalidRequestException> { siteGuard.delete(admin, site.id) }
    }

    @Test
    fun disabledModuleHidesButKeepsTheService() {
        val plan = createPlan()
        val id = appointmentGuard.create(leader, band.id, link(plan.id))!!.id
        guard.updateSettings(manager, site.id, settings(3))
        val token = appointmentService.getTokens(appointmentService.get(id)!!).values.first()
        val program = external.get(token)!!.program!!
        assertEquals(guard.get(manager, plan.id)!!.items.map { listOf(it.title, it.time, it.who, it.key) }, program.items.map { listOf(it.title, it.time, it.who, it.key) })
        assertEquals(Pair(plan.finish, 2), Pair(program.finish, program.items.count { it.song }))
        moduleService.setEnabled("worship", false)
        assertNull(external.get(token)!!.program)
        assertTrue(appointmentGuard.getServices(leader, band.id)!!.isEmpty())
        val hidden = appointmentGuard.update(leader, band.id, id, link(plan.id).copy(serviceId = null))!!
        assertNull(hidden.service)
        assertEquals(0, hidden.songs)
        assertThrows<InvalidRequestException> { appointmentGuard.create(leader, band.id, link(plan.id)) }
        every { provider.now() } returns LocalDateTime.of(2023, 8, 3, 16, 0)
        mailService.process()
        assertTrue(sent.isEmpty())

        moduleService.setEnabled("worship", true)
        assertEquals(plan.id, appointmentGuard.getAppointments(leader, band.id)!!.single { it.id == id }.service?.id)
        mailService.process()
        assertEquals(1, sent.size)
        moduleService.setEnabled("site", false)
        assertTrue(menuProvider.getPermissions(createAccount("worship-manager")).isEmpty())
    }

    @Test
    fun plansCanBeCopied() {
        val plan = createPlan()
        val second = create(start.withHour(11).withMinute(15), plan.id)
        assertEquals(plan.titles(), second.titles())
        assertEquals(listOf("09:35", "11:05", "11:15"), second.times().take(3))
        assertEquals(plan.people.map { it.name }, second.people.map { it.name })
        assertEquals("Mona", second.items[3].who)
        assertTrue(second.items.map { it.id }.none { id -> plan.items.any { it.id == id } })

        val next = create(start.plusWeeks(1), plan.id)
        assertEquals(listOf("Soundcheck", "Türen auf", "Begrüßung", "Predigt"), next.titles())
        assertEquals(listOf("07:50", "09:20", "09:30", "09:33"), next.times())
        assertEquals(listOf("Moderation" to "", "Predigt" to "", "Band" to ""), next.people.map { it.task to it.name })
        assertEquals(listOf("Moderation", "PP"), listOf(next.items[2].who, next.items[2].technique))
    }

    @Test
    fun canceledServicesCannotBeChanged() {
        val plan = createPlan()
        val canceled = guard.cancel(manager, plan.id)!!
        assertEquals(WorshipStatus.CANCELED, canceled.status)
        assertFalse(canceled.canManage || canceled.canEditSongs || canceled.canSelectSongs)
        assertThrows<InvalidRequestException> { add(plan.id, point("X")) }
        assertThrows<InvalidRequestException> { guard.update(manager, plan.id, WorshipChangeRequest("X", start)) }
        assertThrows<InvalidRequestException> { guard.cancel(manager, plan.id) }
        assertThrows<IllegalAccessException> { guard.create(reader, site.id, WorshipChangeRequest("X", start)) }
        assertNull(guard.create(guest, site.id, WorshipChangeRequest("X", start)))
    }

    @Test
    fun lastSungComesFromPastServices() {
        fun lastSung() = songGuard.getAll(leader).associate { it.title to it.lastSung }
        val past = listOf(LocalDateTime.of(2023, 7, 9, 9, 30), LocalDateTime.of(2023, 7, 16, 9, 30), LocalDateTime.of(2023, 7, 23, 9, 30), start).map { create(it).id }
        past.forEach { add(it, song(morning)) }
        guard.cancel(manager, past[2])
        assertEquals(mapOf("Abendlied" to null, "Morgenlied" to LocalDate.of(2023, 7, 16)), lastSung())
        fun usage(from: LocalDate, auth: Authentication = leader) = songGuard.getUsage(auth, from).associate { it.songId to it.count }
        add(past[0], song(morning))
        assertEquals(mapOf(morning.id to 2), usage(LocalDate.of(2023, 7, 9)))
        assertEquals(mapOf(morning.id to 1), usage(LocalDate.of(2023, 7, 10)))
        assertTrue(usage(LocalDate.of(2023, 7, 17)).isEmpty() && usage(LocalDate.of(2023, 7, 9), guest).isEmpty())
        assertEquals(1, guard.getAll(manager, null).size)
        assertEquals(4, guard.getAll(manager, LocalDate.of(2023, 7, 1)).size)
        assertThrows<InvalidRequestException> { songService.delete(actor, morning) }
        songService.delete(actor, evening)
        assertNull(songService.get(evening.id))
    }

    private fun settings(days: Int? = 3, vararg emails: String = arrayOf("team@example.com")) = WorshipSettings(days, LocalTime.of(18, 0), emails.map { WorshipRecipient(it) })

    @Test
    fun settingsAreChecked() {
        assertEquals(WorshipSettings(null, LocalTime.of(18, 0), emptyList()), guard.getSettings(manager, site.id))
        val saved = guard.updateSettings(manager, site.id, settings(3, " Team@Example.com ", "b@example.com"))!!
        assertEquals(listOf("b@example.com", "team@example.com"), saved.recipients.map { it.email })
        assertEquals(saved, guard.getSettings(manager, site.id))
        listOf(settings(-1), settings(15), settings(3, "kein"), settings(3, "a@b"), settings(3, "a@example.com,b@example.com"), settings(3, "a@example.com", "A@example.com"))
            .forEach { assertThrows<InvalidRequestException> { guard.updateSettings(manager, site.id, it) } }
        assertThrows<IllegalAccessException> { guard.getSettings(reader, site.id) }
        assertNull(guard.updateSettings(leader, site.id, settings()))
    }

    @Test
    fun planIsSentWithExcel() {
        val plan = createPlan()
        assertThrows<InvalidRequestException> { guard.send(manager, plan.id) }
        guard.updateSettings(manager, site.id, settings(null, "team@example.com", "b@example.com"))
        assertThrows<IllegalAccessException> { guard.send(reader, plan.id) }
        every { provider.now() } returns timestamp.plusMinutes(1)
        val info = guard.send(manager, plan.id)!!
        assertEquals(timestamp.plusMinutes(1).plusHours(2), info.sent)
        assertFalse(info.changedSinceSent)
        val (mail, recipients) = sent.single()
        assertEquals(setOf("team@example.com", "b@example.com"), recipients.map { it.address }.toSet())
        assertEquals("Minutenprogramm Gottesdienst am Sonntag, 6. August 2023", mail.subject)
        assertTrue(mail.plainText!!.contains("um 9:30 Uhr") && mail.plainText!!.contains("Moderation: Mona"))

        val attachment = mail.attachments.single()
        assertEquals("2023-08-06-minutenprogramm-${plan.id}.xlsx", attachment.name)
        val format = DataFormatter()
        val sheets = XSSFWorkbook(attachment.data.inputStream()).use { workbook ->
            workbook.sheetIterator().asSequence().associate { sheet -> sheet.sheetName to sheet.map { row -> (0..5).map { format.formatCellValue(row.getCell(it)) } } }
        }
        val rows = sheets.getValue("Minutenprogramm")
        assertEquals("Minutenprogramm Gottesdienst", rows[0][0])
        assertEquals(listOf("Besonderes: Taufe", "Opfer: Mission"), listOf(rows[2][0], rows[2][3]))
        assertTrue(rows.contains(listOf("7:50", "Soundcheck", "", "", "", "")))
        assertTrue(rows.contains(listOf("Zeit", "Programmpunkt", "Wer", "Notizen", "Technik", "Min")))
        assertTrue(rows.contains(listOf("9:30", "Lied: Morgenlied", "", "", "", "0:05")))
        assertTrue(rows.contains(listOf("9:35", "Begrüßung", "Mona", "", "PP", "0:03")))
        assertEquals(listOf("10:06", "0:36"), rows.last().let { listOf(it[0], it[5]) })
        assertEquals(listOf("Moderation", "Mona"), sheets.getValue("Daten")[4].take(2))

        every { provider.now() } returns timestamp.plusMinutes(2)
        assertTrue(add(plan.id, point("Segen", 1)).changedSinceSent)
        guard.send(manager, plan.id)
        assertTrue(sent.last().first.subject.startsWith("Aktualisiert: "))
        assertNotNull(guard.export(reader, plan.id))
        assertNull(guard.export(guest, plan.id))
    }

    @Test
    fun plansAreSentOnceWhenDue() {
        val plan = createPlan()
        val empty = create()
        add(empty.id, preparation("Nur Vorlauf", 8, 0))
        val canceled = createPlan()
        guard.cancel(manager, canceled.id)
        guard.updateSettings(manager, site.id, settings(3))
        every { provider.now() } returns LocalDateTime.of(2023, 8, 3, 15, 59)
        mailService.sendDue()
        assertTrue(sent.isEmpty())
        every { provider.now() } returns LocalDateTime.of(2023, 8, 3, 16, 0)
        val late = createPlan()
        mailService.sendDue()
        mailService.sendDue()
        assertEquals(1, sent.size)
        assertNotNull(guard.get(manager, plan.id)!!.sent)
        listOf(empty, canceled, late).forEach { assertNull(guard.get(manager, it.id)!!.sent) }
        guard.updateSettings(manager, site.id, settings(null))
        add(empty.id, point("Predigt", 20))
        mailService.sendDue()
        assertEquals(1, sent.size)
    }

    @Test
    fun planIsPrintedAsPdf() {
        val plan = createPlan()
        add(plan.id, point("Segen & <Lied>", 1).copy(note = "leise \uD83C\uDFB5"))
        val file = guard.exportPdf(reader, plan.id)!!
        val text = Loader.loadPDF(file.inputStream.readBytes()).use { PDFTextStripper().getText(it) }
        listOf("Gottesdienst", "Sonntag, 6. August 2023, 09:30 Uhr", "Taufe", "Moderation", "Mona", "Soundcheck", "Morgenlied", "Abendlied (Es)", "Segen & <Lied>", "10:07").forEach { assertTrue(text.contains(it), it) }
        assertFalse(text.contains("$") || text.contains("null"))
        assertNull(guard.exportPdf(guest, plan.id))
    }
}
