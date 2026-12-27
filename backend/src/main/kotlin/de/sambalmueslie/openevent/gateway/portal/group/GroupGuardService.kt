package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.base.channel.ChannelCrudService
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.channel.api.ChannelChangeRequest
import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleChangeRequest
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class GroupGuardService(
    private val service: GroupCrudService,
    private val infoService: GroupInfoService,
    private val memberService: MemberCrudService,
    private val scheduleService: ScheduleCrudService,
    private val channelService: ChannelCrudService,
    private val referenceService: ReferenceCrudService,
    private val accountService: AccountCrudService,
    private val searchOperator: GroupSearchOperator,
    private val moduleService: ModuleService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private val logger = audit.getLogger("APP Group API")

    fun getAll(auth: Authentication, pageable: Pageable): Page<GroupInfo> =
        auth.checkPermission(PERMISSION_READ) {
            val account = accountService.get(auth) ?: return@checkPermission Page.empty()
            service.getByStatus(GroupStatus.ACTIVE, pageable).map { infoService.getInfo(account, it) }
        }

    fun search(auth: Authentication, request: GroupSearchRequest, pageable: Pageable): GroupSearchResponseTransfer =
        auth.checkPermission(PERMISSION_READ) {
            val status = if (request.status.isEmpty() && !request.ownGroups) setOf(GroupStatus.ACTIVE) else request.status
            val account = accountService.find(auth)
            val response = searchOperator.search(account, request.copy(status = status, restrictToVisible = true), pageable)
            GroupSearchResponseTransfer.create(account, response)
        }

    fun getOwn(auth: Authentication): List<GroupInfo> =
        auth.checkPermission(PERMISSION_READ) {
            val account = accountService.get(auth) ?: return@checkPermission emptyList()
            val groupIds = memberService.getByAccount(account).filter { it.status != MemberStatus.INACTIVE }.map { it.groupId }.toSet()
            service.getByIds(groupIds).filter { isReadable(account, it) }.sortedBy { it.title }.map { infoService.getInfo(account, it) }
        }

    fun get(auth: Authentication, id: Long): GroupInfo? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission null
            infoService.getInfo(account, group)
        }

    fun create(auth: Authentication, request: GroupChangeRequest): Group =
        auth.checkPermission(PERMISSION_READ) {
            logger.traceCreate(auth, request) { service.create(accountService.find(auth), request) }
        }

    fun update(auth: Authentication, id: Long, request: GroupChangeRequest): Group =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission create(auth, request)
            logger.traceUpdate(auth, request) { service.update(account, group.id, request) }
        }

    fun delete(auth: Authentication, id: Long): Group? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            logger.traceDelete(auth) { service.delete(account, group.id) }
        }

    fun getMembers(auth: Authentication, id: Long): List<GroupMemberInfo> =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission emptyList()
            if (!memberService.findByAccount(group, account).isActive()) throw IllegalAccessException("Only active members can access the members of a group")
            infoService.getMembers(account, group)
        }

    fun getMailInfo(auth: Authentication, id: Long): GroupMailInfo? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            infoService.getMailInfo(account, group)
        }

    fun getEvents(auth: Authentication, id: Long, pageable: Pageable): Page<GroupEventInfo> =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission Page.empty()
            if (!memberService.findByAccount(group, account).isActive()) throw IllegalAccessException("Only active members can access the events of a group")
            if (!moduleService.isEnabled(EventModule.KEY)) return@checkPermission Page.empty()
            service.getUpcomingEvents(group, pageable).map { GroupEventInfo.create(it) }
        }

    fun getAnnouncements(auth: Authentication, id: Long, pageable: Pageable): Page<GroupAnnouncementInfo> =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission Page.empty()
            if (!memberService.findByAccount(group, account).isActive()) throw IllegalAccessException("Only active members can access the announcements of a group")
            service.getAnnouncements(group, pageable).map { infoService.getAnnouncementInfo(it) }
        }

    fun addAnnouncement(auth: Authentication, id: Long, request: AnnouncementChangeRequest): GroupAnnouncementInfo? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_ANNOUNCEMENT_ADDED, id.toString(), request) {
                infoService.getAnnouncementInfo(service.addAnnouncement(account, group, request))
            }
        }

    fun removeAnnouncement(auth: Authentication, id: Long, announcementId: Long): GroupAnnouncementInfo? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_ANNOUNCEMENT_REMOVED, id.toString(), announcementId) {
                service.removeAnnouncement(account, group, announcementId)?.let { infoService.getAnnouncementInfo(it) }
            }
        }

    fun join(auth: Authentication, id: Long, request: MemberJoinRequest): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission null
            if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group $id is not active")
            if (!isRequestAllowed(group, account)) throw InvalidRequestException("Group $id does not accept requests")
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_REQUESTED, id.toString(), request) { memberService.request(account, group, request) }
        }

    fun leave(auth: Authentication, id: Long): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val account = accountService.find(auth)
            val group = service.get(id) ?: return@checkPermission null
            val member = memberService.findByAccount(group, account) ?: return@checkPermission null
            if (memberService.isLastLeader(group, member)) throw InvalidRequestException("The last leader cannot leave group $id")
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_LEFT, id.toString()) { memberService.delete(account, member.id) }
        }

    fun updateSharing(auth: Authentication, id: Long, request: MemberSharingRequest): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val account = accountService.find(auth)
            val group = service.get(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_SHARING_CHANGED, id.toString(), request) { memberService.updateSharing(account, group, request) }
        }

    fun setAddress(auth: Authentication, id: Long, addressId: Long?): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val account = accountService.find(auth)
            val group = service.get(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_ADDRESS_CHANGED, id.toString()) { memberService.updateAddress(account, group, addressId) }
        }

    fun confirmMember(auth: Authentication, id: Long, memberId: Long): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_CONFIRMED, id.toString(), memberId) { memberService.confirm(account, group, memberId) }
        }

    fun rejectMember(auth: Authentication, id: Long, memberId: Long): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_REJECTED, id.toString(), memberId) { memberService.reject(account, group, memberId) }
        }

    fun setMemberRole(auth: Authentication, id: Long, memberId: Long, role: MemberRole): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_ROLE_CHANGED, id.toString(), role) { memberService.updateRole(account, group, memberId, role) }
        }

    fun setMemberResponsibilities(auth: Authentication, id: Long, memberId: Long, responsibilityIds: Set<Long>): Member? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_RESPONSIBILITIES_CHANGED, id.toString(), responsibilityIds) {
                memberService.setResponsibilities(account, group, memberId, responsibilityIds)
            }
        }

    fun addSchedule(auth: Authentication, id: Long, request: ScheduleChangeRequest): Schedule? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_SCHEDULE_ADDED, id.toString(), request) {
                scheduleService.create(account, request).also { service.assign(group, it) }
            }
        }

    fun updateSchedule(auth: Authentication, id: Long, scheduleId: Long, request: ScheduleChangeRequest): Schedule? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            val schedule = service.getSchedules(group).find { it.id == scheduleId } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_SCHEDULE_CHANGED, id.toString(), request) { scheduleService.update(account, schedule.id, request) }
        }

    fun removeSchedule(auth: Authentication, id: Long, scheduleId: Long): Schedule? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            val schedule = service.getSchedules(group).find { it.id == scheduleId } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_SCHEDULE_REMOVED, id.toString(), scheduleId) {
                service.revoke(group, schedule)
                scheduleService.delete(account, schedule.id)
            }
        }

    fun getChannels(auth: Authentication, id: Long): List<Channel> =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission emptyList()
            service.getChannels(account, group)
        }

    fun addChannel(auth: Authentication, id: Long, request: ChannelChangeRequest): Channel? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_CHANNEL_ADDED, id.toString(), request) {
                channelService.create(account, request).also { service.assign(group, it) }
            }
        }

    fun updateChannel(auth: Authentication, id: Long, channelId: Long, request: ChannelChangeRequest): Channel? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            val channel = service.getChannels(account, group).find { it.id == channelId } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_CHANNEL_CHANGED, id.toString(), request) { channelService.update(account, channel.id, request) }
        }

    fun removeChannel(auth: Authentication, id: Long, channelId: Long): Channel? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkPermission null
            val channel = service.getChannels(account, group).find { it.id == channelId } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_CHANNEL_REMOVED, id.toString(), channelId) { channelService.delete(account, channel.id) }
        }

    fun getReferences(auth: Authentication, id: Long): List<Reference> =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getReadable(auth, id) ?: return@checkPermission emptyList()
            service.getReferences(account, group)
        }

    fun addReference(auth: Authentication, id: Long, request: ReferenceChangeRequest): Reference? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_ADDED, id.toString(), request) {
                referenceService.create(account, request).also { service.assign(group, it) }
            }
        }

    fun updateReference(auth: Authentication, id: Long, referenceId: Long, request: ReferenceChangeRequest): Reference? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            val reference = service.getReferences(account, group).find { it.id == referenceId } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_CHANGED, id.toString(), request) { referenceService.update(account, reference.id, request) }
        }

    fun removeReference(auth: Authentication, id: Long, referenceId: Long): Reference? =
        auth.checkPermission(PERMISSION_READ) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkPermission null
            val reference = service.getReferences(account, group).find { it.id == referenceId } ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_REMOVED, id.toString(), referenceId) { referenceService.delete(account, reference.id) }
        }

    private fun getReadable(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = service.get(id) ?: return null
        val account = accountService.find(auth)
        return if (isReadable(account, group)) Pair(group, account) else null
    }

    private fun isReadable(account: Account, group: Group): Boolean {
        return group.status != GroupStatus.DRAFT || memberService.findByAccount(group, account).isModerator()
    }

    private fun getIfModerator(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = service.get(id) ?: return null
        val account = accountService.find(auth)
        if (!memberService.findByAccount(group, account).isModerator()) throw IllegalAccessException("You are not allowed to change that group")
        return Pair(group, account)
    }

    private fun getIfLeader(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = service.get(id) ?: return null
        val account = accountService.find(auth)
        if (!memberService.findByAccount(group, account).isLeader()) throw IllegalAccessException("Only a leader is allowed to do that")
        return Pair(group, account)
    }

    private fun isRequestAllowed(group: Group, account: Account): Boolean {
        val members = service.getMembers(group)
        if (members.any { it.accountId == account.id && it.status != MemberStatus.INACTIVE }) return true
        return group.calculateAvailability(members.count { it.isActive() }) == GroupAvailability.OPEN
    }

    fun getAreas(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_READ) { service.getAreas(pageable) }

    fun getArea(auth: Authentication, areaId: Long) = auth.checkPermission(PERMISSION_READ) { service.getArea(areaId) }

    fun getProperties(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_READ) { service.getProperties(pageable) }

    fun getProperty(auth: Authentication, propertyId: Long) = auth.checkPermission(PERMISSION_READ) { service.getProperty(propertyId) }

    fun getResponsibilities(auth: Authentication, pageable: Pageable) = auth.checkPermission(PERMISSION_READ) { service.getResponsibilities(pageable) }

    fun getResponsibility(auth: Authentication, responsibilityId: Long) = auth.checkPermission(PERMISSION_READ) { service.getResponsibility(responsibilityId) }
}
