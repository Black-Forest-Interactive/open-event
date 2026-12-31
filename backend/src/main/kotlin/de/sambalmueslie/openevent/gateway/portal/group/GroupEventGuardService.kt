package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.event.GroupEventService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupEventGuardService(
    private val service: GroupEventService,
    private val groupService: GroupCrudService,
    private val eventService: EventCrudService,
    private val memberService: MemberCrudService,
    private val accessService: GroupAccessService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private val logger = audit.getLogger("APP Group Event API")

    fun getOptions(auth: Authentication): List<GroupEventHost> {
        val account = accountService.get(auth) ?: return emptyList()
        val groupIds = memberService.getByAccount(account).filter { it.isLeader() }.map { it.groupId }.toSet()
        return groupService.getByIds(groupIds).filter { it.status == GroupStatus.ACTIVE }.sortedBy { it.title }.map { GroupEventHost.create(it, true) }
    }

    fun getHost(auth: Authentication, eventId: Long): GroupEventHostInfo? {
        val account = accountService.get(auth) ?: return null
        val event = eventService.get(eventId)?.takeIf { it.published || it.owner.id == account.id } ?: return null
        return getInfo(auth, account, service.getHost(event))
    }

    fun setHost(auth: Authentication, eventId: Long, groupId: Long): GroupEventHostInfo? =
        withOwnEvent(auth, eventId) { account, event ->
            val group = groupService.get(groupId) ?: throw InvalidRequestException("Cannot find group $groupId")
            if (!memberService.findByAccount(group, account).isLeader()) throw IllegalAccessException("Only a leader is allowed to publish events for group $groupId")
            if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group $groupId is not active")
            change(auth, account, event, group)
        }

    fun clearHost(auth: Authentication, eventId: Long): GroupEventHostInfo? =
        withOwnEvent(auth, eventId) { account, event -> change(auth, account, event, null) }

    private fun change(auth: Authentication, account: Account, event: Event, group: Group?): GroupEventHostInfo? =
        logger.traceAction(auth, AuditAction.GROUP_EVENT_HOST_CHANGED, event.id.toString(), group?.id?.toString() ?: "") {
            service.setHost(event, group)
            getInfo(auth, account, group)
        }

    private fun getInfo(auth: Authentication, account: Account, group: Group?) =
        GroupEventHostInfo(group?.let { GroupEventHost.create(it, accessService.isReadable(account, it, PERMISSION_READ in auth.getRealmRoles())) })

    private fun withOwnEvent(auth: Authentication, eventId: Long, action: (Account, Event) -> GroupEventHostInfo?): GroupEventHostInfo? {
        val account = accountService.get(auth) ?: return null
        val event = eventService.get(eventId) ?: return null
        if (event.owner.id != account.id) throw IllegalAccessException("Only the owner is allowed to change the host of event $eventId")
        return action(account, event)
    }

}
