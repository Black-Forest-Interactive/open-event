package de.sambalmueslie.openevent.core.module.group.notification

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class GroupNotificationHandlerTest {

    private val group = Group(1, GroupType.HOME, "title", "", "", GroupStatus.ACTIVE, 5)
    private val leader = account(10)
    private val user = account(20)
    private val requested = member(user, MemberRole.MEMBER, MemberStatus.REQUESTED)

    private val listener = slot<MemberChangeListener>()
    private val memberService = mockk<MemberCrudService> { every { register(capture(listener)) } returns Unit }
    private val groupService = mockk<GroupCrudService>(relaxed = true)
    private val accountService = mockk<AccountCrudService>()
    private val service = mockk<NotificationService>(relaxed = true)

    init {
        GroupNotificationHandler(groupService, memberService, accountService, service, mockk(relaxed = true))
        listOf(leader, user, account(30), account(40), account(50)).forEach {
            every { accountService.get(it.id) } returns it
            every { accountService.getInfo(it) } returns info(it)
        }
        every { groupService.getMembers(group) } returns listOf(
            member(leader, MemberRole.LEADER, MemberStatus.ACTIVE),
            member(account(30), MemberRole.HOST, MemberStatus.ACTIVE),
            member(account(40), MemberRole.MEMBER, MemberStatus.ACTIVE),
            member(account(50), MemberRole.HOST, MemberStatus.INACTIVE),
            requested
        )
    }

    private fun account(id: Long) = Account(id, null, "account-$id", "", LocalDateTime.of(2026, 1, 1, 0, 0), null, false, false)
    private fun info(account: Account) = AccountInfo(account.id, account.name, "", "${account.id}@test.de", "", "", "de")
    private fun member(account: Account, role: MemberRole, status: MemberStatus) = Member(account.id, account.id, group.id, role, status, "note", false, false, null, false, LocalDateTime.of(2026, 1, 1, 0, 0))

    @Test
    fun requestIsMailedToLeadersAndHosts() {
        listener.captured.handleRequested(user, group, requested)
        val event = NotificationEvent("group.member.requested", user, GroupMemberContent(group, "account-20", "note"))
        verify(exactly = 1) { service.process(event, listOf(info(leader), info(account(30)))) }
    }

    @Test
    fun decisionIsMailedToTheRequestingAccount() {
        listener.captured.handleConfirmed(leader, group, requested.copy(status = MemberStatus.ACTIVE))
        listener.captured.handleRejected(leader, group, requested)
        listOf("group.member.confirmed", "group.member.rejected").forEach { key ->
            val event = NotificationEvent(key, leader, GroupMemberContent(group, "account-20", "note"))
            verify(exactly = 1) { service.process(event, listOf(info(user))) }
        }
    }
}
