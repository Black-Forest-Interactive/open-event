package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.*
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupInvitationState
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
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
