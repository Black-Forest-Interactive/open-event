package de.sambalmueslie.openevent.core.module.group.notification

import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.group.GroupChangeListener
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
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
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import jakarta.inject.Singleton

@Singleton
class GroupNotificationHandler(
    private val groupService: GroupCrudService,
    memberService: MemberCrudService,
    private val accountService: AccountCrudService,
    private val service: NotificationService,
    private val settingsService: SettingsService,
) : NotificationHandler, GroupChangeListener {

    companion object {
        const val KEY_GROUP_ANNOUNCEMENT_ADDED = "group.announcement.added"
        const val KEY_GROUP_MEMBER_REQUESTED = "group.member.requested"
        const val KEY_GROUP_MEMBER_ADDED = "group.member.added"
        const val KEY_GROUP_MEMBER_CONFIRMED = "group.member.confirmed"
        const val KEY_GROUP_MEMBER_REJECTED = "group.member.rejected"
    }

    init {
        groupService.register(this)
        memberService.register(object : MemberChangeListener {
            override fun handleRequested(actor: Account, group: Group, member: Member) = memberRequested(actor, group, member)
            override fun handleAdded(actor: Account, group: Group, member: Member) = memberAdded(actor, group, member)
            override fun handleConfirmed(actor: Account, group: Group, member: Member) = memberDecided(actor, group, member, KEY_GROUP_MEMBER_CONFIRMED)
            override fun handleRejected(actor: Account, group: Group, member: Member) = memberDecided(actor, group, member, KEY_GROUP_MEMBER_REJECTED)
        })
    }

    override fun getName(): String = GroupNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_GROUP_ANNOUNCEMENT_ADDED, "Group announcement added", ""),
            NotificationTypeChangeRequest(KEY_GROUP_MEMBER_REQUESTED, "Group member requested", ""),
            NotificationTypeChangeRequest(KEY_GROUP_MEMBER_ADDED, "Group member added", ""),
            NotificationTypeChangeRequest(KEY_GROUP_MEMBER_CONFIRMED, "Group member confirmed", ""),
            NotificationTypeChangeRequest(KEY_GROUP_MEMBER_REJECTED, "Group member rejected", ""),
        )
    }

    override fun announcementAdded(actor: Account, group: Group, announcement: Announcement) {
        service.process(
            NotificationEvent(KEY_GROUP_ANNOUNCEMENT_ADDED, actor, GroupAnnouncementContent(group, announcement)),
            getRecipients(actor, groupService.getMembers(group).filter { it.status == MemberStatus.ACTIVE })
        )
    }

    private fun memberRequested(actor: Account, group: Group, member: Member) {
        val content = GroupMemberContent(group, accountService.getInfo(actor).getTitle(), member.note)
        val moderators = groupService.getMembers(group).filter { it.status == MemberStatus.ACTIVE && it.role != MemberRole.MEMBER }
        service.process(NotificationEvent(KEY_GROUP_MEMBER_REQUESTED, actor, content), getRecipients(actor, moderators))
    }

    private fun memberAdded(actor: Account, group: Group, member: Member) {
        val recipient = getRecipients(actor, listOf(member)).firstOrNull() ?: return
        val content = GroupMemberContent(group, accountService.getInfo(actor).getTitle(), "", settingsService.getPortalUrl())
        service.processPersonal(NotificationEvent(KEY_GROUP_MEMBER_ADDED, actor, content), recipient)
    }

    private fun memberDecided(actor: Account, group: Group, member: Member, key: String) {
        val recipients = getRecipients(actor, listOf(member))
        val recipient = recipients.firstOrNull() ?: return
        service.process(NotificationEvent(key, actor, GroupMemberContent(group, recipient.getTitle(), member.note)), recipients)
    }

    private fun getRecipients(actor: Account, members: List<Member>): List<AccountInfo> {
        return members
            .filter { it.accountId != actor.id }
            .mapNotNull { accountService.get(it.accountId) }
            .map { accountService.getInfo(it) }
    }
}
