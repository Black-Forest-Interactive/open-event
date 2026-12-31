package de.sambalmueslie.openevent.gateway.backoffice

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.InsufficientPermissionsException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.backoffice.group.GroupGuardService
import de.sambalmueslie.openevent.integration.getAuthentication
import de.sambalmueslie.openevent.testdata.SiteTestData
import io.micronaut.test.annotation.TransactionMode
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@MicronautTest(transactionMode = TransactionMode.SINGLE_TRANSACTION)
class GroupGuardServiceTest : TimeBasedTest() {

    @Inject
    lateinit var guard: GroupGuardService

    @Inject
    lateinit var service: GroupCrudService

    @Inject
    lateinit var areaService: AreaCrudService

    @Inject
    lateinit var siteService: SiteCrudService

    @Inject
    lateinit var accountService: AccountCrudService

    @Inject
    lateinit var searchOperator: GroupSearchOperator

    private val office = getAuthentication("office@group.de", "group-office", true, "group.admin")
    private val chief = getAuthentication("chief@group.de", "group-chief", true, "group.admin", "site.admin")
    private val user = getAuthentication("user@group.de", "group-user", true, "group.read")

    private lateinit var group: Group
    private var personId = 0L

    @BeforeEach
    fun setup() {
        searchOperator.rebuild()
        val actor = accountService.validate(office, "de").account
        listOf(chief, user).forEach { accountService.validate(it, "de") }
        personId = accountService.getOrCreate(actor, "Pia", "Neu", "pia@group.de").id
        val area = areaService.create(actor, AreaChangeRequest("Weststadt", 49.0, 8.4, 1500), emptyMap())
        group = guard.create(office, GroupChangeRequest(GroupType.TEAM, "Technik", "short", "long", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap()))
    }

    @Test
    fun officeHandsOverTheLead() {
        val own = guard.getMembers(office, group.id).single()
        assertTrue(own.lastLeader)
        assertThrows<InvalidRequestException> { guard.removeMember(office, group.id, own.id) }

        val member = guard.addMember(office, group.id, personId)!!
        assertThrows<InvalidRequestException> { guard.addMember(office, group.id, personId) }
        guard.setMemberRole(office, group.id, member.id, MemberRole.LEADER)
        guard.removeMember(office, group.id, own.id)

        val left = guard.getMembers(office, group.id).single()
        assertEquals(listOf(member.id, MemberRole.LEADER, "pia@group.de", true, true), listOf(left.id, left.role, left.account.email, left.withoutLogin, left.lastLeader))
        guard.addMember(office, group.id, accountService.find(user).id)
        assertEquals(listOf(MemberRole.LEADER, MemberRole.MEMBER), guard.getMembers(office, group.id).map { it.role })
    }

    @Test
    fun membersWithPermissionsNeedTheSiteAdmin() {
        val actor = accountService.find(office)
        val site = siteService.create(actor, SiteTestData.createRequest())
        assertNull(guard.getInfo(office, group.id)!!.site)
        service.assign(group, siteService.createPermissionSet(actor, site, PermissionSetChangeRequest("set", "", setOf("room.manage"))))

        assertFalse(guard.getInfo(office, group.id)!!.canManageMembers)
        assertThrows<InsufficientPermissionsException> { guard.addMember(office, group.id, personId) }
        assertTrue(guard.getInfo(chief, group.id)!!.canManageMembers)
        assertEquals(personId, guard.addMember(chief, group.id, personId)!!.accountId)
    }

    @Test
    fun othersHaveNoAccess() {
        val member = guard.getMembers(office, group.id).single()
        assertThrows<InsufficientPermissionsException> { guard.getInfo(user, group.id) }
        assertThrows<InsufficientPermissionsException> { guard.getMembers(user, group.id) }
        assertThrows<InsufficientPermissionsException> { guard.addMember(user, group.id, personId) }
        assertThrows<InsufficientPermissionsException> { guard.setMemberRole(user, group.id, member.id, MemberRole.MEMBER) }
        assertThrows<InsufficientPermissionsException> { guard.removeMember(user, group.id, member.id) }
        assertNull(guard.getInfo(office, -1))
        assertNull(guard.addMember(office, -1, personId))
    }
}
