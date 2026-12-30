package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayPlanRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroupChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsServiceChangeRequest
import de.sambalmueslie.openevent.core.module.worship.music.KidsMusicMailService
import de.sambalmueslie.openevent.core.module.worship.music.api.KidsMusicSettings
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.api.SongChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountSetupRequest
import de.sambalmueslie.openevent.core.platform.account.api.ProfileChangeRequest
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.portal.kids.KidsGuardService
import de.sambalmueslie.openevent.gateway.portal.kids.KidsMusicGuardService
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
import de.sambalmueslie.openevent.gateway.portal.song.SongGuardService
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
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.LocalTime

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class KidsMusicTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var permissionSetService: PermissionSetCrudService

    @Inject
    lateinit var referenceService: ReferenceCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var siteGuard: SiteGuardService

    @Inject
    lateinit var songService: SongService

    @Inject
    lateinit var songGuard: SongGuardService

    @Inject
    lateinit var kidsGuard: KidsGuardService

    @Inject
    lateinit var menuGuard: MenuGuardService

    @Inject
    lateinit var mailService: KidsMusicMailService

    @Inject
    lateinit var guard: KidsMusicGuardService

    private val sent = mutableListOf<Pair<Mail, List<MailParticipant>>>()
    private val mailSender = mockk<MailSender>(relaxed = true)

    @MockBean(MailSender::class)
    fun mailSender() = mailSender

    private val kidsLeader = auth("music-kids")
    private val leader = auth("music-leader")
    private val member = auth("music-member")
    private val guest = auth("music-guest")

    private lateinit var actor: Account
    private lateinit var site: Site
    private lateinit var kids: Group
    private lateinit var team: Group
    private lateinit var first: Song
    private lateinit var second: Song
    private val sunday = LocalDate.of(2023, 8, 6)

    private fun auth(name: String) = getAuthentication("$name@test.de", name, true)

    @BeforeEach
    fun setup() {
        actor = createAccount("music-actor")
        listOf("kids", "leader", "member", "guest").forEach { createAccount("music-$it") }
        site = siteService.create(actor, SiteTestData.createRequest())
        kids = createGroup(GroupType.KIDS, "Entdecker", "music-kids" to MemberRole.LEADER)
        team = createGroup(GroupType.TEAM, "Musikteam", "music-leader" to MemberRole.LEADER, "music-member" to MemberRole.MEMBER)
        kidsGuard.updateGroup(kidsLeader, kids.id, KidsGroupChangeRequest(6, 9, null, emptyList()))
        first = songService.create(site, SongChangeRequest("Morgenlied", "Anna", "G"))
        second = songService.create(site, SongChangeRequest("Abendlied", "Bert"))
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest("Lieder", "", setOf("song.read"))), createAccount("music-leader"))
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest("Pflege", "", setOf("song.manage"))), createAccount("music-actor"))
        clearMocks(mailSender)
        every { mailSender.send(any(), any<List<MailParticipant>>(), any(), any<Boolean>()) } answers { sent.add(firstArg<Mail>() to secondArg()) }
    }

    @AfterEach
    fun reset() {
        every { provider.now() } returns timestamp
    }

    private fun createAccount(externalId: String) = accountStorage.findByExternalId(externalId) ?: accountService.setup(
        accountService.getSystemAccount(),
        AccountSetupRequest(AccountChangeRequest(externalId, "", externalId), ProfileChangeRequest(email = "$externalId@test.de", firstName = externalId, lastName = "", language = "de"))
    ).let { accountStorage.get(it.id)!! }

    private fun createGroup(type: GroupType, title: String, vararg members: Pair<String, MemberRole>): Group {
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        val group = groupService.create(actor, GroupChangeRequest(type, title, "", "", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()), emptyMap())
        groupService.assign(group, site, false)
        members.forEach { (name, role) -> memberService.create(actor, group, createAccount(name), MemberChangeRequest(role, MemberStatus.ACTIVE, "", false, false, null)) }
        memberService.findByAccount(group, actor)?.let { memberService.delete(actor, it.id) }
        return group
    }

    private fun settings(days: Int? = null) = KidsMusicSettings(team.id, days, LocalTime.of(18, 0))
    private fun choose(days: Int? = null) = guard.updateSettings(createAccountAuth(), site.id, settings(days))!!
    private fun createAccountAuth(): Authentication {
        permissionSetService.assign(siteService.createPermissionSet(actor, site, PermissionSetChangeRequest("Gruppen", "", setOf("group.read", "group.manage"))), createAccount("music-actor"))
        return auth("music-actor")
    }

    private fun setSongs(auth: Authentication, date: LocalDate, vararg songs: Song) = guard.setSongs(auth, site.id, date, songs.map { it.id })
    private fun plan(weeks: Long) = kidsGuard.planDays(kidsLeader, kids.id, KidsDayPlanRequest(sunday, sunday.plusWeeks(weeks), listOf(KidsServiceChangeRequest(LocalTime.of(9, 30), LocalTime.of(10, 50), 2))))!!
    private fun songs(date: LocalDate, auth: Authentication = leader) = guard.get(auth, site.id)!!.days.single { it.date == date }.songs.map { it.title }

    @Test
    fun accessFollowsTheGroups() {
        fun inMenu(auth: Authentication) = menuGuard.get(auth).groups.flatMap { it.items }.any { it.key == "kids" }
        assertNull(guard.get(leader, site.id))
        assertEquals(listOf(true, false), listOf(kidsLeader, leader).map { inMenu(it) })
        assertThrows<InvalidRequestException> { guard.updateSettings(kidsLeader, site.id, settings()) }

        val info = choose()
        assertEquals(listOf("Musikteam", 2, true), listOf(info.team?.title, info.recipients, info.canManage))
        assertEquals(listOf(MemberRole.LEADER, MemberRole.MEMBER), info.members.map { it.role })
        assertTrue(info.members.all { it.account.email.isEmpty() })
        assertEquals(listOf(true, true, true, false), listOf(kidsLeader, leader, member, guest).map { inMenu(it) })
        assertEquals(listOf(1, 1, 1, 0), listOf(kidsLeader, leader, member, guest).map { guard.getSites(it).size })
        assertEquals(listOf(true to false, true to true, false to false), listOf(kidsLeader, leader, member).map { auth -> guard.get(auth, site.id)!!.let { it.canManage to it.canSelectSongs } })
        assertNull(guard.get(member, site.id)!!.settings)
        assertNull(guard.get(guest, site.id))

        assertNotNull(guard.updateSettings(leader, site.id, settings(3)))
        assertThrows<IllegalAccessException> { guard.updateSettings(leader, site.id, settings().copy(groupId = null)) }
        assertThrows<IllegalAccessException> { guard.updateSettings(member, site.id, settings()) }
        assertThrows<InvalidRequestException> { guard.updateSettings(leader, site.id, settings(15)) }
        assertNull(guard.updateSettings(kidsLeader, site.id, settings().copy(groupId = null))!!.team)
    }

    @Test
    fun songsArePlannedPerSunday() {
        choose()
        assertEquals(4, guard.get(leader, site.id)!!.days.size)
        val days = plan(1)
        assertEquals(listOf(sunday, sunday.plusWeeks(1)), guard.get(leader, site.id)!!.days.map { it.date })
        setSongs(leader, sunday, second, first)
        assertEquals(listOf("Abendlied", "Morgenlied"), songs(sunday, member))
        setSongs(kidsLeader, sunday, first)
        assertEquals(listOf("Morgenlied"), songs(sunday))
        assertThrows<IllegalAccessException> { setSongs(kidsLeader, sunday, first, second) }
        assertThrows<IllegalAccessException> { setSongs(member, sunday, first) }
        assertNull(setSongs(guest, sunday, first))

        val foreign = songService.create(siteService.create(actor, SiteTestData.createRequest(name = "other")), SongChangeRequest("Fremd", "Clara"))
        assertThrows<InvalidRequestException> { setSongs(leader, sunday, foreign) }
        assertThrows<InvalidRequestException> { setSongs(leader, sunday, first, first) }
        assertThrows<InvalidRequestException> { setSongs(leader, sunday.plusDays(1), first) }
        assertThrows<InvalidRequestException> { songGuard.delete(auth("music-actor"), first.id) }
        assertNotNull(songGuard.delete(auth("music-actor"), second.id))

        kidsGuard.setCanceled(kidsLeader, kids.id, days.first().id, true)
        assertEquals(listOf(sunday.plusWeeks(1)), guard.get(leader, site.id)!!.days.map { it.date })
    }

    @Test
    fun usageCountsPastSundays() {
        choose()
        val days = plan(2)
        setSongs(leader, sunday, first, second)
        setSongs(leader, sunday.plusWeeks(1), first)
        setSongs(leader, sunday.plusWeeks(2), first)
        fun usage() = guard.get(member, site.id)!!.usage.associate { it.title to (it.count to it.lastSung) }
        assertTrue(usage().isEmpty())
        every { provider.now() } returns sunday.plusWeeks(1).atTime(20, 0)
        assertEquals(mapOf("Morgenlied" to (2 to sunday.plusWeeks(1)), "Abendlied" to (1 to sunday)), usage())
        kidsGuard.setCanceled(kidsLeader, kids.id, days[1].id, true)
        assertEquals(1 to sunday, usage()["Morgenlied"])
        every { provider.now() } returns sunday.plusMonths(7).atTime(20, 0)
        assertEquals(0 to sunday, usage()["Abendlied"])
    }

    @Test
    fun songsAreSentToTheTeam() {
        songGuard.addFolder(auth("music-actor"), site.id, ReferenceChangeRequest("Noten", "https://cloud.example.com/s/noten"))
        songGuard.addReference(auth("music-actor"), first.id, ReferenceChangeRequest("Akkorde", "https://cloud.example.com/s/akkorde"))
        assertThrows<InvalidRequestException> { guard.send(kidsLeader, site.id, sunday) }
        choose()
        assertThrows<InvalidRequestException> { guard.send(leader, site.id, sunday) }
        setSongs(leader, sunday, first, second)
        assertThrows<IllegalAccessException> { guard.send(member, site.id, sunday) }
        assertEquals(2, guard.send(leader, site.id, sunday)!!.amount)
        val (mail, recipients) = sent.single()
        assertEquals("Lieder für den Kindergottesdienst am Sonntag, 6. August 2023", mail.subject)
        assertEquals(listOf("music-leader", "music-member").map { accountService.getInfo(createAccount(it)).email }.toSet(), recipients.map { it.address }.toSet())
        assertEquals(accountService.getInfo(createAccount("music-leader")).email, mail.replyTo!!.address)
        val text = guard.get(member, site.id)!!.days.single { it.date == sunday }.text
        assertTrue(mail.plainText!!.endsWith(text))
        listOf("1. Morgenlied (G)\n   Akkorde: https://cloud.example.com/s/akkorde\n2. Abendlied", "Noten: https://cloud.example.com/s/noten").forEach { assertTrue(text.contains(it), text) }
    }

    @Test
    fun songsAreSentOnceWhenDue() {
        plan(2)
        choose()
        setSongs(leader, sunday, first)
        fun at(day: Int, hour: Int): Int {
            every { provider.now() } returns LocalDate.of(2023, 8, day).atTime(hour, 0)
            mailService.sendDue()
            return sent.size
        }
        assertEquals(0, at(3, 10))
        choose(3)
        assertEquals(0, at(3, 15))
        assertEquals(1, at(3, 16))
        assertEquals(1, at(4, 10))
        assertEquals(1, at(10, 16))
        setSongs(leader, sunday.plusWeeks(1), second)
        assertEquals(1, at(11, 10))
        setSongs(leader, sunday.plusWeeks(2), second)
        assertEquals(1, at(17, 15))
        assertEquals(2, at(18, 9))
        assertNull(sent.last().first.replyTo)
        assertTrue(sent.last().first.plainText!!.contains("20. August 2023"))
    }

    @Test
    fun switchingOnLateSendsNothing() {
        plan(1)
        choose()
        setSongs(leader, sunday, first)
        setSongs(leader, sunday.plusWeeks(1), second)
        every { provider.now() } returns LocalDate.of(2023, 8, 3).atTime(17, 0)
        choose(3)
        mailService.sendDue()
        assertTrue(sent.isEmpty())
        every { provider.now() } returns LocalDate.of(2023, 8, 10).atTime(17, 0)
        mailService.sendDue()
        assertTrue(sent.single().first.subject.endsWith("13. August 2023"))
    }

    @Test
    fun foldersBelongToTheSite() {
        val admin = getAuthentication("music-admin@test.de", "music-admin", true, "site.admin")
        createAccount("music-admin")
        val manager = auth("music-actor")
        val request = ReferenceChangeRequest("Noten", "https://cloud.example.com/s/noten")
        val notes = songGuard.addFolder(manager, site.id, request)!!
        val records = songGuard.addFolder(manager, site.id, request.copy(title = "Aufnahmen"))!!
        assertEquals(listOf(records, notes), songGuard.sortFolders(manager, site.id, listOf(records.id, notes.id)))
        assertEquals(listOf(records, notes), songGuard.getSites(leader).single().folders)
        assertEquals("Chor", songGuard.updateFolder(manager, site.id, notes.id, request.copy(title = "Chor"))!!.title)
        assertThrows<InvalidRequestException> { songGuard.addFolder(manager, site.id, request.copy(url = "http://cloud.example.com")) }
        assertThrows<InvalidRequestException> { songGuard.sortFolders(manager, site.id, listOf(notes.id)) }
        assertThrows<IllegalAccessException> { songGuard.addFolder(leader, site.id, request) }
        assertNull(songGuard.addFolder(guest, site.id, request))
        assertNotNull(songGuard.removeFolder(manager, site.id, records.id))
        assertNull(songGuard.removeFolder(manager, site.id, records.id))

        listOf(first, second).forEach { songService.delete(actor, it) }
        listOf(kids, team).forEach { groupService.delete(actor, it.id) }
        assertNotNull(siteGuard.delete(admin, site.id))
        assertNull(referenceService.get(notes.id))
    }
}
