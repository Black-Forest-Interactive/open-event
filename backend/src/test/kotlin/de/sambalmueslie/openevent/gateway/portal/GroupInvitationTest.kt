package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.*
import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberAddRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledReason
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupInvitationState
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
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
class GroupInvitationTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var memberService: MemberCrudService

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

    private fun createAccount(externalId: String) = accountStorage.create(AccountChangeRequest(externalId, "", externalId))

    private fun account(auth: Authentication) = accountStorage.findByExternalId(auth.attributes["sub"].toString())!!

    private fun createPermissionSet(site: Site, vararg roles: String) =
        siteService.createPermissionSet(actor, site, PermissionSetChangeRequest("set", "", roles.toSet()))

    private fun permit(auth: Authentication, site: Site, vararg roles: String): PermissionSet =
        createPermissionSet(site, *roles).also { permissionSetService.assign(it, account(auth)) }

    private fun createSiteGroup(visibleForAll: Boolean = false): Group =
        guard.create(leader, request).also { groupService.assign(it, site, visibleForAll) }

    private fun state(auth: Authentication, token: String) = guard.findInvitation(auth, token)?.state

    private val helper = MemberAddRequest(" Hanna ", "Helfer", "Hanna.Helfer@Test.de")

    @Test
    fun peopleAreAddedByEmailAndLinkedAtTheFirstLogin() {
        val group = createSiteGroup()
        val added = mutableListOf<Long>()
        memberService.register(object : MemberChangeListener {
            override fun handleAdded(actor: Account, group: Group, member: Member) { added.add(member.id) }
        })
        val member = guard.addMember(leader, group.id, helper)!!
        assertEquals(listOf(member.id), added)
        assertEquals(Pair(MemberRole.MEMBER, MemberStatus.ACTIVE), Pair(member.role, member.status))
        val account = accountService.findByEmail("hanna.helfer@test.de")!!
        assertEquals(listOf(member.accountId, null, false), listOf(account.id, account.externalId, account.idpLinked))
        assertThrows<InvalidRequestException> { guard.addMember(leader, group.id, helper) }

        val info = guard.getMembers(leader, group.id).single { it.id == member.id }
        assertEquals(listOf("Hanna", "Helfer", "", true, true), listOf(info.account.firstName, info.account.lastName, info.account.email, info.withoutLogin, info.canRemove))

        val unverified = Authentication.build("h", listOf("group.read"), mapOf("email" to "hanna.helfer@test.de", "sub" to "hanna-id", "email_verified" to false))
        assertNull(accountService.get(unverified))
        val verified = Authentication.build("h", listOf("group.read"), mapOf("email" to "hanna.helfer@test.de", "sub" to "hanna-id", "email_verified" to true))
        val linked = accountService.validate(verified, "de")
        assertEquals(listOf(account.id, "hanna-id", true, false), listOf(linked.account.id, linked.account.externalId, linked.account.idpLinked, linked.created))
        assertEquals(false, guard.getMembers(leader, group.id).single { it.id == member.id }.withoutLogin)
        assertEquals(false, guard.getMembers(verified, group.id).single { it.role == MemberRole.LEADER }.canRemove)
    }

    @Test
    fun confirmedLeadersVouchForTheirPeople() {
        val group = createSiteGroup()
        val first = guard.addMember(leader, group.id, helper)!!.accountId
        assertEquals(AccountStatus.NEW, accountService.get(first)!!.status)
        accountService.confirm(accountService.getSystemAccount(), actor.id)
        val second = guard.addMember(leader, group.id, helper.copy(email = "second@test.de"))!!.accountId
        assertEquals(Pair(AccountStatus.CONFIRMED, actor.id), accountService.get(second)!!.let { Pair(it.status, it.confirmedBy) })
        guard.createInvitation(leader, group.id)!!.let { guard.acceptInvitation(user, it.token) }
        assertEquals(AccountStatus.NEW, account(user).status)
        accountService.disable(actor, first, AccountDisableRequest(AccountDisabledReason.MISUSE, " Notiz "))
        val other = createSiteGroup()
        assertThrows<InvalidRequestException> { guard.addMember(leader, other.id, helper) }

        val free = guard.create(leader, request)
        val requested = guard.join(admin.let { getAuthentication("admin@test.de", "admin-id", true, "group.read") }, free.id, MemberJoinRequest("", false, false, null))!!
        guard.confirmMember(leader, free.id, requested.id)
        assertEquals(AccountStatus.NEW, account(admin).status)
    }

    @Test
    fun onlyTheLeadershipOfASiteGroupAddsPeople() {
        val group = createSiteGroup()
        val free = guard.create(leader, request)
        assertEquals(listOf(true, false), listOf(group, free).map { guard.get(leader, it.id)!!.canAddMembers })
        assertThrows<IllegalAccessException> { guard.addMember(leader, free.id, helper) }
        assertThrows<IllegalAccessException> { guard.addMember(user, group.id, helper) }
        listOf(helper.copy(email = "hanna"), helper.copy(firstName = " "), helper.copy(lastName = "x".repeat(101)))
            .forEach { assertThrows<InvalidRequestException>(it.toString()) { guard.addMember(leader, group.id, it) } }
        assertNull(accountService.findByEmail("hanna.helfer@test.de"))
        guard.createInvitation(leader, group.id)!!.let { guard.acceptInvitation(user, it.token) }
        assertThrows<IllegalAccessException> { guard.addMember(user, group.id, helper) }
    }

    @Test
    fun membersAreRemovedButNotTheLastLeader() {
        val group = createSiteGroup()
        val member = guard.addMember(leader, group.id, helper)!!
        val joined = guard.createInvitation(leader, group.id)!!.let { guard.acceptInvitation(user, it.token) }!!
        val own = guard.getMembers(leader, group.id).single { it.role == MemberRole.LEADER }.id
        assertThrows<IllegalAccessException> { guard.removeMember(user, group.id, member.id) }
        guard.setMemberRole(leader, group.id, joined.id, MemberRole.HOST)
        assertThrows<InvalidRequestException> { guard.removeMember(user, group.id, own) }
        guard.setMemberRole(leader, group.id, member.id, MemberRole.LEADER)
        assertThrows<IllegalAccessException> { guard.removeMember(user, group.id, member.id) }
        guard.setMemberRole(leader, group.id, member.id, MemberRole.MEMBER)
        assertEquals(member.id, guard.removeMember(user, group.id, member.id)!!.id)
        assertEquals(2, guard.getMembers(leader, group.id).size)
        assertThrows<InvalidRequestException> { guard.removeMember(leader, group.id, member.id) }
    }

    @Test
    fun invitedPeopleJoinWithoutRole() {
        val group = createSiteGroup()
        assertNull(guard.getInvitation(leader, group.id))
        val link = guard.createInvitation(leader, group.id)!!
        assertEquals(link, guard.getInvitation(leader, group.id))
        assertThrows<InsufficientPermissionsException> { guard.get(guest, group.id) }

        val info = guard.findInvitation(guest, link.token)!!
        assertEquals(listOf(group.title, site.name, GroupInvitationState.OPEN), listOf(info.title, info.site, info.state))
        assertEquals("", info.invitedBy?.email)
        val member = guard.acceptInvitation(guest, link.token)!!
        assertEquals(Pair(MemberRole.MEMBER, MemberStatus.ACTIVE), Pair(member.role, member.status))
        assertEquals(member, guard.acceptInvitation(guest, link.token))
        assertEquals(GroupInvitationState.MEMBER, state(guest, link.token))
        assertNotNull(guard.get(guest, group.id))
        assertThrows<IllegalAccessException> { guard.createInvitation(guest, group.id) }
        assertThrows<IllegalAccessException> { guard.getInvitation(guest, group.id) }
    }

    @Test
    fun onlyTheLatestLinkIsValid() {
        val group = createSiteGroup()
        val old = guard.createInvitation(leader, group.id)!!
        val link = guard.createInvitation(leader, group.id)!!
        assertNull(guard.findInvitation(user, old.token))
        assertNull(guard.acceptInvitation(user, old.token))
        assertNotNull(guard.findInvitation(user, link.token))

        guard.revokeInvitation(leader, group.id)
        assertNull(guard.acceptInvitation(user, link.token))
        assertNull(guard.findInvitation(user, "unknown"))
        assertNull(groupService.getMembers(group).find { it.accountId == account(user).id })
    }

    @Test
    fun linksExpireAndNeedAnActiveGroup() {
        val group = createSiteGroup()
        val link = guard.createInvitation(leader, group.id)!!
        val created = provider.now()
        every { provider.now() } returns created.plusDays(13)
        assertNotNull(guard.findInvitation(user, link.token))
        guard.update(leader, group.id, request.copy(status = GroupStatus.ENDED))
        assertNull(guard.findInvitation(user, link.token))
        assertThrows<InvalidRequestException> { guard.createInvitation(leader, group.id) }
        guard.update(leader, group.id, request)
        every { provider.now() } returns link.expires
        assertNull(guard.acceptInvitation(user, link.token))
        assertNull(guard.getInvitation(leader, group.id))
        every { provider.now() } returns created
    }

    @Test
    fun maxMembersAndAccessAreChecked() {
        val group = createSiteGroup()
        val link = guard.createInvitation(leader, group.id)!!
        guard.update(leader, group.id, request.copy(maxMembers = 1, openForRequests = false))
        assertEquals(GroupInvitationState.FULL, state(user, link.token))
        assertThrows<InvalidRequestException> { guard.acceptInvitation(user, link.token) }
        guard.update(leader, group.id, request.copy(maxMembers = 2, openForRequests = false))
        assertEquals(MemberStatus.ACTIVE, guard.acceptInvitation(user, link.token)?.status)

        val open = guard.create(leader, request)
        val other = guard.createInvitation(leader, open.id)!!
        assertEquals(GroupInvitationState.NO_ACCESS, state(guest, other.token))
        assertThrows<IllegalAccessException> { guard.acceptInvitation(guest, other.token) }
    }

    @Test
    fun requestsAreConfirmedByTheLink() {
        val group = createSiteGroup(true)
        val requested = guard.join(user, group.id, MemberJoinRequest("note", true, false))!!
        val member = guard.acceptInvitation(user, guard.createInvitation(leader, group.id)!!.token)!!
        assertEquals(requested.id, member.id)
        assertEquals(MemberStatus.ACTIVE, member.status)
        assertTrue(member.sharePhone)
    }

    @Test
    fun managersCannotGainPermissionsByLink() {
        val group = createSiteGroup()
        permit(guest, site, "group.read", "group.manage")
        val link = guard.createInvitation(guest, group.id)!!
        assertEquals(GroupInvitationState.OPEN, state(user, link.token))

        groupService.assign(group, createPermissionSet(site, "room.manage"))
        assertNull(guard.acceptInvitation(guest, link.token))
        assertThrows<IllegalAccessException> { guard.createInvitation(guest, group.id) }
        assertNotNull(guard.acceptInvitation(user, guard.createInvitation(leader, group.id)!!.token))
    }
}
