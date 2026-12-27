package de.sambalmueslie.openevent.core.module.group.activity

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
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.activity.ActivitySourceStorage
import de.sambalmueslie.openevent.core.platform.activity.ActivityTypeStorage
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.db.ActivitySubscriberRelationService
import de.sambalmueslie.openevent.core.platform.activity.handler.BaseActivityHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
class GroupActivityHandler(
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val accountService: AccountCrudService,
    service: ActivityCrudService,
    typeStorage: ActivityTypeStorage,
    sourceStorage: ActivitySourceStorage,
    subscriberService: ActivitySubscriberRelationService,
) : BaseActivityHandler(service, typeStorage, sourceStorage, subscriberService, logger), GroupChangeListener {

    companion object {
        private val logger = LoggerFactory.getLogger(GroupActivityHandler::class.java)
        private const val SOURCE = "group"
        private const val TYPE_ANNOUNCEMENT_ADDED = "group.announcement.added"
        private const val TYPE_MEMBER_REQUESTED = "group.member.requested"
        private const val TYPE_MEMBER_CONFIRMED = "group.member.confirmed"
        private const val TYPE_MEMBER_REJECTED = "group.member.rejected"
    }

    override fun getSourceKey(): String = SOURCE

    override fun getTypes(): Set<String> = setOf(TYPE_ANNOUNCEMENT_ADDED, TYPE_MEMBER_REQUESTED, TYPE_MEMBER_CONFIRMED, TYPE_MEMBER_REJECTED)

    override fun registerListener() {
        groupService.register(this)
        memberService.register(object : MemberChangeListener {
            override fun handleRequested(actor: Account, group: Group, member: Member) = memberRequested(actor, group)
            override fun handleConfirmed(actor: Account, group: Group, member: Member) = memberDecided(actor, group, member, TYPE_MEMBER_CONFIRMED)
            override fun handleRejected(actor: Account, group: Group, member: Member) = memberDecided(actor, group, member, TYPE_MEMBER_REJECTED)
        })
    }

    private fun memberRequested(actor: Account, group: Group) {
        val title = "${group.title} - ${accountService.getInfo(actor).getTitle()}"
        val activity = create(actor, ActivityChangeRequest(title, group.id), TYPE_MEMBER_REQUESTED) ?: return
        val moderatorIds = groupService.getMembers(group)
            .filter { it.status == MemberStatus.ACTIVE && it.role != MemberRole.MEMBER }
            .map { it.accountId }.toSet()
        notify(actor, activity, moderatorIds)
    }

    private fun memberDecided(actor: Account, group: Group, member: Member, type: String) {
        val activity = create(actor, ActivityChangeRequest(group.title, group.id), type) ?: return
        notify(actor, activity, setOf(member.accountId))
    }

    override fun announcementAdded(actor: Account, group: Group, announcement: Announcement) {
        val activity = create(actor, ActivityChangeRequest(group.title, group.id), TYPE_ANNOUNCEMENT_ADDED) ?: return
        val memberIds = groupService.getMembers(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
        notify(actor, activity, memberIds)
    }
}
