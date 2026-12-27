package de.sambalmueslie.openevent.core.logic.group

import de.sambalmueslie.openevent.TimeBasedTest
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.area.db.AreaStorage
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.permission.db.PermissionSetAccountRelationRepository
import de.sambalmueslie.openevent.core.base.permission.db.PermissionSetStorage
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.testdata.AccountTestData
import io.micronaut.test.annotation.MockBean
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.inject.Inject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

@MicronautTest(transactional = false)
class GroupPermissionRollbackTest : TimeBasedTest() {

    @Inject
    lateinit var accountStorage: AccountStorage

    @Inject
    lateinit var areaStorage: AreaStorage

    @Inject
    lateinit var groupStorage: GroupStorage

    @Inject
    lateinit var groupService: GroupCrudService

    @Inject
    lateinit var memberStorage: MemberStorage

    @Inject
    lateinit var memberService: MemberCrudService

    @Inject
    lateinit var permissionSetStorage: PermissionSetStorage

    private val accountRelationRepository = mockk<PermissionSetAccountRelationRepository>(relaxed = true)

    @MockBean(PermissionSetAccountRelationRepository::class)
    fun accountRelationRepository() = accountRelationRepository

    @Test
    fun failedSyncKeepsMembershipAndGroupUnchanged() {
        every { accountRelationRepository.save(any()) } throws IllegalStateException("assign failed")
        every { accountRelationRepository.deleteByPermissionSetIdAndAccountId(any(), any()) } throws IllegalStateException("revoke failed")
        val listener = mockk<MemberChangeListener>(relaxed = true)
        memberService.register(listener)

        val active = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "", false, false, null)
        val account = accountStorage.create(AccountTestData.accountRequest(externalId = "rollback-member"))
        val visitor = accountStorage.create(AccountTestData.accountRequest(externalId = "rollback-visitor"))
        val area = areaStorage.create(AreaChangeRequest("rollback", 49.0, 8.4, 1500), emptyMap())
        val request = GroupChangeRequest(GroupType.TEAM, "title", "short", "long", GroupStatus.ACTIVE, area.id, emptySet(), emptySet(), emptyMap())
        val group = groupStorage.create(request, emptyMap())
        val permissionSet = permissionSetStorage.create(PermissionSetChangeRequest("Leitung", "", setOf("group.read")), emptyMap())
        val member = memberStorage.create(active, account, group)
        groupStorage.assign(group, permissionSet)

        try {
            assertThrows(IllegalStateException::class.java) { memberService.create(account, group, visitor, active) }
            assertNull(memberService.findByAccount(group, visitor))

            assertThrows(IllegalStateException::class.java) { memberService.update(account, member.id, active.copy(status = MemberStatus.INACTIVE)) }
            assertEquals(MemberStatus.ACTIVE, memberService.get(member.id)?.status)

            assertThrows(IllegalStateException::class.java) { memberService.delete(account, member.id) }
            assertEquals(member, memberService.findByAccount(group, account))

            assertThrows(IllegalStateException::class.java) { groupService.update(account, group.id, request.copy(status = GroupStatus.ENDED)) }
            assertEquals(GroupStatus.ACTIVE, groupService.get(group.id)?.status)
            assertEquals(GroupStatus.ACTIVE, groupStorage.getByIds(setOf(group.id)).single().status)

            assertThrows(IllegalStateException::class.java) { groupService.revoke(group, permissionSet) }
            assertEquals(listOf(permissionSet), groupService.getPermissionSets(group))

            verify(exactly = 0) { listener.handleCreated(any(), any()) }
            verify(exactly = 0) { listener.handleUpdated(any(), any()) }
            verify(exactly = 0) { listener.handleDeleted(any(), any()) }
        } finally {
            memberStorage.get(group).forEach { memberStorage.delete(it.id) }
            groupStorage.delete(group.id)
            permissionSetStorage.delete(permissionSet.id)
            areaStorage.delete(area.id)
            listOf(account, visitor).forEach { accountStorage.delete(it.id) }
        }
    }
}
