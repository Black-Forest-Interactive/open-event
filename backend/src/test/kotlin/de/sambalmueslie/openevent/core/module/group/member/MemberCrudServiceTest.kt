package de.sambalmueslie.openevent.core.module.group.member

import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.module.group.GroupPermissionService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class MemberCrudServiceTest {

    private val storage = mockk<MemberStorage>()
    private val listener = mockk<MemberChangeListener>(relaxed = true)
    private val addressService = mockk<AddressCrudService>()
    private val permissionService = mockk<GroupPermissionService> {
        every { syncAfter(any(), any<() -> Any?>()) } answers { secondArg<() -> Any?>().invoke() }
    }
    private val service = MemberCrudService(storage, addressService, mockk(), permissionService, mockk { every { canManageMembers(any(), any()) } returns false }).also { it.register(listener) }

    private val group = Group(1, GroupType.TEAM, "title", "", "", GroupStatus.ACTIVE, 5)
    private val moderator = account(10)
    private val user = account(20)
    private val joinRequest = MemberJoinRequest("note", sharePhone = true, shareEmail = false)
    private val requestedChange = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.REQUESTED, "note", true, false, null)

    private fun account(id: Long) = Account(id, null, "account-$id", "", LocalDateTime.of(2026, 1, 1, 0, 0), null, false, false)
    private fun member(status: MemberStatus) = Member(200, user.id, group.id, MemberRole.MEMBER, status, "note", true, false, null, false, LocalDateTime.of(2026, 1, 1, 0, 0))

    private fun mockModerator(role: MemberRole = MemberRole.LEADER, status: MemberStatus = MemberStatus.ACTIVE) {
        every { storage.findByAccount(group, moderator) } returns Member(100, moderator.id, group.id, role, status, "", false, false, null, false, LocalDateTime.of(2026, 1, 1, 0, 0))
    }

    @Test
    fun requestCreatesOpenMember() {
        val expected = member(MemberStatus.REQUESTED)
        every { storage.findByAccount(group, user) } returns null
        every { storage.create(requestedChange, user, group) } returns expected

        assertEquals(expected, service.request(user, group, joinRequest))
        verify(exactly = 1) { listener.handleCreated(user, expected) }
    }

    @Test
    fun requestKeepsActiveMember() {
        every { storage.findByAccount(group, user) } returns member(MemberStatus.ACTIVE)

        assertEquals(member(MemberStatus.ACTIVE), service.request(user, group, joinRequest))
        verify(exactly = 0) { storage.update(any(), any()) }
    }

    @Test
    fun repeatedRequestUpdatesNoteAndSharing() {
        every { storage.get(200) } returns member(MemberStatus.REQUESTED)
        val updated = member(MemberStatus.REQUESTED).copy(note = "new", sharePhone = false, shareEmail = true)
        every { storage.findByAccount(group, user) } returns member(MemberStatus.REQUESTED)
        every { storage.update(200, requestedChange.copy(note = "new", sharePhone = false, shareEmail = true)) } returns updated

        assertEquals(updated, service.request(user, group, MemberJoinRequest("new", sharePhone = false, shareEmail = true)))
    }

    @Test
    fun tooLongNoteIsRejected() {
        every { storage.findByAccount(group, user) } returns null

        assertThrows(InvalidRequestException::class.java) { service.request(user, group, joinRequest.copy(note = "a".repeat(1001))) }
    }

    @Test
    fun inactiveMemberCanRequestAgain() {
        every { storage.findByAccount(group, user) } returns member(MemberStatus.INACTIVE)
        every { storage.get(200) } returns member(MemberStatus.INACTIVE)
        every { storage.update(200, requestedChange) } returns member(MemberStatus.REQUESTED)

        assertEquals(MemberStatus.REQUESTED, service.request(user, group, joinRequest).status)
    }

    @Test
    fun deleteByGroupDeletesAllMembers() {
        val first = member(MemberStatus.ACTIVE)
        val second = first.copy(id = 201, accountId = 21)
        every { storage.get(group) } returns listOf(first, second)
        every { storage.get(200) } returns first
        every { storage.get(201) } returns second
        every { storage.delete(200) } returns first
        every { storage.delete(201) } returns second

        service.deleteByGroup(moderator, group)

        verify(exactly = 1) { listener.handleDeleted(moderator, first) }
        verify(exactly = 1) { listener.handleDeleted(moderator, second) }
    }

    @Test
    fun leaderAndHostCanConfirm() {
        val confirmed = member(MemberStatus.ACTIVE)
        every { storage.get(200) } returns member(MemberStatus.REQUESTED)
        every { storage.get(group) } returns listOf(member(MemberStatus.REQUESTED))
        every { storage.update(200, MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "note", true, false, null)) } returns confirmed

        listOf(MemberRole.LEADER, MemberRole.HOST).forEach { role ->
            mockModerator(role)
            assertEquals(confirmed, service.confirm(moderator, group, 200))
        }
        verify(exactly = 2) { listener.handleUpdated(moderator, confirmed) }
    }

    @Test
    fun rejectDeletesRequest() {
        val requested = member(MemberStatus.REQUESTED)
        mockModerator()
        every { storage.get(group) } returns listOf(requested)
        every { storage.get(200) } returns requested
        every { storage.delete(200) } returns requested

        assertEquals(requested, service.reject(moderator, group, 200))
        verify(exactly = 1) { listener.handleDeleted(moderator, requested) }
    }

    @Test
    fun updateSharingChangesOnlySharing() {
        val existing = member(MemberStatus.ACTIVE).copy(role = MemberRole.HOST)
        val updated = existing.copy(sharePhone = false, shareEmail = true, shareBirthday = true)
        every { storage.findByAccount(group, user) } returns existing
        every { storage.get(200) } returns existing
        every { storage.update(200, MemberChangeRequest(MemberRole.HOST, MemberStatus.ACTIVE, "note", false, true, null, true)) } returns updated

        assertEquals(updated, service.updateSharing(user, group, MemberSharingRequest(sharePhone = false, shareEmail = true, shareBirthday = true)))
        verify(exactly = 1) { listener.handleUpdated(user, updated) }
    }

    @Test
    fun updateSharingRequiresMembership() {
        every { storage.findByAccount(group, user) } returns null

        assertThrows(InvalidRequestException::class.java) { service.updateSharing(user, group, MemberSharingRequest(sharePhone = true, shareEmail = true)) }
    }

    @Test
    fun ownAddressCanBeOfferedAndWithdrawn() {
        val existing = member(MemberStatus.ACTIVE)
        val offered = existing.copy(addressId = 7)
        val change = MemberChangeRequest(MemberRole.MEMBER, MemberStatus.ACTIVE, "note", true, false, 7)
        every { addressService.getData(7) } returns mockk { every { accountId } returns user.id }
        every { storage.findByAccount(group, user) } returns existing
        every { storage.get(200) } returns existing
        every { storage.update(200, change) } returns offered
        assertEquals(offered, service.updateAddress(user, group, 7))

        every { storage.findByAccount(group, user) } returns offered
        every { storage.get(200) } returns offered
        every { storage.update(200, change.copy(addressId = null)) } returns existing
        assertEquals(existing, service.updateAddress(user, group, null))
    }

    @Test
    fun foreignOrUnknownAddressIsRejected() {
        val existing = member(MemberStatus.ACTIVE)
        every { storage.findByAccount(group, user) } returns existing
        every { storage.get(200) } returns existing
        every { addressService.getData(7) } returns mockk { every { accountId } returns moderator.id }
        every { addressService.getData(8) } returns null

        assertThrows(InvalidRequestException::class.java) { service.updateAddress(user, group, 7) }
        assertThrows(InvalidRequestException::class.java) { service.updateAddress(user, group, 8) }

        every { storage.findByAccount(group, user) } returns null
        assertThrows(InvalidRequestException::class.java) { service.request(user, group, joinRequest.copy(addressId = 7)) }
    }

    @Test
    fun othersCannotDecide() {
        every { storage.findByAccount(group, user) } returns member(MemberStatus.REQUESTED)
        assertThrows(IllegalAccessException::class.java) { service.confirm(user, group, 200) }

        mockModerator(role = MemberRole.MEMBER)
        assertThrows(IllegalAccessException::class.java) { service.confirm(moderator, group, 200) }

        mockModerator(status = MemberStatus.INACTIVE)
        assertThrows(IllegalAccessException::class.java) { service.reject(moderator, group, 200) }
    }

    @Test
    fun onlyOpenRequestsOfTheGroupCanBeDecided() {
        mockModerator()
        listOf(emptyList(), listOf(member(MemberStatus.ACTIVE))).forEach { members ->
            every { storage.get(group) } returns members
            assertThrows(InvalidRequestException::class.java) { service.confirm(moderator, group, 200) }
            assertThrows(InvalidRequestException::class.java) { service.reject(moderator, group, 200) }
        }
    }
}
