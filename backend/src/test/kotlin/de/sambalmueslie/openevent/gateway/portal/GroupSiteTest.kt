package de.sambalmueslie.openevent.gateway.portal

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.infrastructure.geo.GeoLocationResolver
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.channel.api.ChannelType
import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.*
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.site.SiteGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupGuardService
import de.sambalmueslie.openevent.gateway.portal.group.GroupSiteOption
import de.sambalmueslie.openevent.gateway.portal.menu.MenuGuardService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class GroupSiteTest : TimeBasedTest() {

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

    private fun listed(auth: Authentication) = guard.getAll(auth, Pageable.from(0)).content.map { it.group.id }.toSet()

    private fun found(auth: Authentication, status: Set<GroupStatus> = emptySet()) =
        guard.search(auth, GroupSearchRequest(status = status), Pageable.from(0, 20)).result.content.map { it.id.toLong() }.toSet()

    private fun <T> eventually(expected: T, provider: () -> T) {
        repeat(30) {
            if (provider() == expected) return
            Thread.sleep(100)
        }
        assertEquals(expected, provider())
    }

    @Test
    fun siteGroupsAreOnlyVisibleForMembersAndReaders() {
        val home = guard.create(leader, request)
        val group = createSiteGroup()

        assertEquals(setOf(home.id), listed(user))
        assertEquals(setOf(home.id, group.id), listed(leader))
        eventually(setOf(home.id)) { found(user) }
        eventually(setOf(home.id, group.id)) { found(leader) }
        assertNull(guard.get(user, group.id))
        assertNull(guard.join(user, group.id, MemberJoinRequest("", false, false)))
        assertThrows<InsufficientPermissionsException> { listed(guest) }
        assertThrows<InsufficientPermissionsException> { guard.get(guest, group.id) }

        permit(user, other, "group.read")
        assertNull(guard.get(user, group.id))
        permit(guest, site, "group.read")
        assertEquals(setOf(group.id), listed(guest))
        assertEquals(setOf(group.id), found(guest))
        assertNotNull(guard.get(guest, group.id))
        assertNull(guard.get(guest, home.id))
        assertThrows<InsufficientPermissionsException> { guard.create(guest, request) }
    }

    @Test
    fun visibleForAllNeedsAnActiveSite() {
        val group = createSiteGroup(true)
        assertEquals(setOf(group.id), listed(user))
        eventually(setOf(group.id)) { found(user) }
        assertThrows<InsufficientPermissionsException> { listed(guest) }

        siteService.update(actor, site.id, SiteTestData.createRequest(status = SiteStatus.ARCHIVED))
        permit(user, site, "group.read", "group.manage")
        assertEquals(emptySet<Long>(), listed(user))
        assertEquals(emptySet<Long>(), found(user))
        assertNull(guard.get(user, group.id))
        assertThrows<IllegalAccessException> { guard.update(user, group.id, request) }
        assertEquals(setOf(group.id), listed(leader))
        assertEquals(setOf(group.id), found(leader))
    }

    @Test
    fun membersNeedNoGlobalRole() {
        val group = createSiteGroup(true)
        val set = permit(guest, site, "group.read")
        val member = guard.join(guest, group.id, MemberJoinRequest("", false, false))!!
        permissionSetService.revoke(set, account(guest))
        assertNotNull(guard.get(guest, group.id))
        guard.confirmMember(leader, group.id, member.id)

        assertEquals(listOf(group.id), guard.getOwn(guest).map { it.group.id })
        eventually(setOf(group.id)) { found(guest) }
        assertEquals(2, guard.getMembers(guest, group.id).size)
        assertThrows<IllegalAccessException> { guard.update(guest, group.id, request) }

        moduleService.setEnabled(SiteModule.KEY, false)
        assertNotNull(guard.get(guest, group.id))
        assertNull(guard.get(user, group.id))
        moduleService.setEnabled(SiteModule.KEY, true)

        guard.leave(guest, group.id)
        assertThrows<InsufficientPermissionsException> { guard.get(guest, group.id) }
    }

    @Test
    fun managersNeedReadAndManage() {
        val group = createSiteGroup()
        permit(guest, site, "group.manage")
        assertThrows<InsufficientPermissionsException> { guard.update(guest, group.id, request) }
        permit(guest, site, "group.read")

        assertEquals("Neu", guard.update(guest, group.id, request.copy(title = "Neu")).title)
        guard.update(guest, group.id, request.copy(status = GroupStatus.DRAFT))
        assertTrue(guard.get(guest, group.id)!!.canEdit)
        eventually(setOf(group.id)) { found(guest, setOf(GroupStatus.DRAFT)) }
        guard.update(guest, group.id, request)
        assertThrows<IllegalAccessException> { guard.addChannel(guest, group.id, ChannelChangeRequest(ChannelType.SIGNAL, "chat", "https://signal.group/#abc")) }
        assertThrows<IllegalAccessException> { guard.getAnnouncements(guest, group.id, Pageable.from(0)) }

        val created = guard.create(guest, site.id, request)
        assertEquals(GroupSite(site.id, false), groupService.getSite(created))
        assertThrows<IllegalAccessException> { guard.create(guest, other.id, request) }
        assertNotNull(guard.delete(guest, group.id))
    }

    @Test
    fun sitesAreOnlyOfferedToManagers() {
        createSiteGroup(true)
        assertEquals(emptyList<GroupSiteOption>(), guard.getSites(user))
        permit(guest, other, "group.read")
        assertEquals(emptyList<GroupSiteOption>(), guard.getSites(guest))
        permit(guest, site, "group.read", "group.manage")
        assertEquals(listOf(GroupSiteOption(site.id, site.name)), guard.getSites(guest))
        assertThrows<InsufficientPermissionsException> { guard.create(guest, request) }
    }

    @Test
    fun managersSeeNoContactData() {
        val group = createSiteGroup(true)
        val member = guard.join(user, group.id, MemberJoinRequest("note", true, true, null, true))!!
        permit(guest, site, "group.read", "group.manage")

        val requested = guard.getMembers(guest, group.id).single { it.id == member.id }
        assertEquals("note", requested.note)
        assertTrue(requested.account.email.isEmpty())
        assertEquals(MemberStatus.ACTIVE, guard.confirmMember(guest, group.id, member.id)?.status)
        assertEquals(MemberRole.LEADER, guard.setMemberRole(guest, group.id, member.id, MemberRole.LEADER)?.role)
        val active = guard.getMembers(guest, group.id).single { it.id == member.id }
        assertTrue(active.account.email.isEmpty() && active.phone.isEmpty() && active.mobile.isEmpty())
        assertNull(active.birthday)
        assertNull(active.meetingPlace)
    }

    @Test
    fun managersCannotGainPermissions() {
        val group = createSiteGroup()
        groupService.assign(group, createPermissionSet(site, "room.manage"))
        permit(guest, site, "group.read", "group.manage")
        val own = guard.join(guest, group.id, MemberJoinRequest("", false, false))!!

        assertThrows<IllegalAccessException> { guard.confirmMember(guest, group.id, own.id) }
        assertThrows<IllegalAccessException> { guard.setMemberRole(guest, group.id, own.id, MemberRole.LEADER) }
        assertThrows<IllegalAccessException> { guard.getMembers(guest, group.id) }
        assertThrows<IllegalAccessException> { guard.update(guest, group.id, request.copy(status = GroupStatus.ENDED)) }
        assertFalse(guard.get(guest, group.id)!!.canManageMembers)
        assertEquals("Neu", guard.update(guest, group.id, request.copy(title = "Neu")).title)
        assertNotNull(guard.confirmMember(leader, group.id, own.id))
    }

    @Test
    fun onlyManagersChangeTheSite() {
        val group = guard.create(leader, request)
        val change = GroupSiteChangeRequest(site.id)
        assertThrows<IllegalAccessException> { guard.setSite(leader, group.id, change) }
        permit(leader, site, "group.read", "group.manage")
        permit(user, site, "group.read", "group.manage")
        assertThrows<IllegalAccessException> { guard.setSite(user, group.id, change) }

        assertEquals(false, guard.setSite(leader, group.id, change)?.site?.visibleForAll)
        assertEquals(true, guard.setSite(user, group.id, change.copy(visibleForAll = true))?.site?.visibleForAll)
        assertThrows<IllegalAccessException> { guard.setSite(user, group.id, GroupSiteChangeRequest(other.id)) }
        permit(guest, other, "group.read", "group.manage")
        assertThrows<IllegalAccessException> { guard.setSite(guest, group.id, GroupSiteChangeRequest(other.id)) }
        assertNull(guard.removeSite(user, group.id)?.site)
        assertNull(groupService.getSite(group))
    }

    @Test
    fun backofficeAssignsGroups() {
        val group = guard.create(leader, request)
        assertEquals(listOf(SiteGroup(group, true)), siteGuard.assignGroup(admin, site.id, group.id, true))
        assertThrows<InvalidRequestException> { siteGuard.delete(admin, site.id) }
        assertNull(siteGuard.revokeGroup(admin, other.id, group.id))
        assertEquals(listOf(SiteGroup(group, false)), siteGuard.assignGroup(admin, other.id, group.id, false))
        assertEquals(emptyList<SiteGroup>(), siteGuard.getGroups(admin, site.id))
        assertThrows<InsufficientPermissionsException> { siteGuard.assignGroup(leader, site.id, group.id, true) }
        assertNotNull(siteGuard.delete(admin, site.id))

        guard.delete(leader, group.id)
        assertEquals(emptyList<SiteGroup>(), siteGuard.getGroups(admin, other.id))
        assertNotNull(siteGuard.delete(admin, other.id))
    }

    @Test
    fun menuItemDependsOnSiteAccess() {
        fun menu(auth: Authentication) = menuGuard.get(auth).groups.flatMap { it.items }.map { it.key }.filter { it == "group" || it == "team" }
        val group = createSiteGroup()
        assertEquals(listOf("group", "team"), menu(user))
        assertEquals(emptyList<String>(), menu(guest))

        permit(guest, site, "group.read")
        assertEquals(listOf("team"), menu(guest))
        eventually(setOf(group.id)) { found(guest) }

        moduleService.setEnabled(SiteModule.KEY, false)
        assertEquals(emptyList<String>(), menu(guest))
        moduleService.setEnabled(SiteModule.KEY, true)
    }
}
