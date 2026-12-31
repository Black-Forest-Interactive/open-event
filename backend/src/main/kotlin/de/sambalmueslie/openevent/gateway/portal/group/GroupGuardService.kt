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
import de.sambalmueslie.openevent.core.getRealmRoles
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupSiteChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.event.GroupEventService
import de.sambalmueslie.openevent.core.module.group.invitation.GroupInvitationService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberAddRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberJoinRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberSharingRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.GroupSearchOperator
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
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
    private val accessService: GroupAccessService,
    private val siteService: SiteCrudService,
    private val invitationService: GroupInvitationService,
    private val eventService: GroupEventService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_READ = "group.read"
    }

    private val logger = audit.getLogger("APP Group API")

    fun getAll(auth: Authentication, pageable: Pageable): Page<GroupInfo> =
        checkAccess(auth) {
            val account = accountService.get(auth) ?: return@checkAccess Page.empty()
            accessService.getByStatus(account, canReadAll(auth), GroupStatus.ACTIVE, pageable).map { infoService.getInfo(account, it) }
        }

    fun search(auth: Authentication, request: GroupSearchRequest, pageable: Pageable): GroupSearchResponseTransfer =
        checkAccess(auth) {
            val status = if (request.status.isEmpty() && !request.ownGroups) setOf(GroupStatus.ACTIVE) else request.status
            val account = accountService.find(auth)
            val visibility = accessService.getVisibility(account, canReadAll(auth))
            val response = searchOperator.search(account, request.copy(status = status, visibility = visibility), pageable)
            GroupSearchResponseTransfer.create(account, response, visibility.managedSiteIds)
        }

    fun getOwn(auth: Authentication): List<GroupInfo> =
        checkAccess(auth) {
            val account = accountService.get(auth) ?: return@checkAccess emptyList()
            val groupIds = memberService.getByAccount(account).filter { it.status != MemberStatus.INACTIVE }.map { it.groupId }.toSet()
            service.getByIds(groupIds).filter { accessService.isReadable(account, it, canReadAll(auth)) }.sortedBy { it.title }.map { infoService.getInfo(account, it) }
        }

    fun get(auth: Authentication, id: Long): GroupInfo? =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess null
            infoService.getInfo(account, group)
        }

    fun create(auth: Authentication, request: GroupChangeRequest): Group =
        auth.checkPermission(PERMISSION_READ) {
            logger.traceCreate(auth, request) { service.create(accountService.find(auth), request) }
        }

    fun create(auth: Authentication, siteId: Long, request: GroupChangeRequest): Group =
        checkAccess(auth) {
            val account = accountService.find(auth)
            val site = getManagedSite(account, siteId)
            logger.traceCreate(auth, request) { service.create(account, site, request) }
        }

    fun getSites(auth: Authentication): List<GroupSiteOption> =
        checkAccess(auth) {
            val account = accountService.get(auth) ?: return@checkAccess emptyList()
            accessService.getVisibility(account, false).managedSiteIds.mapNotNull { siteService.get(it) }.map { GroupSiteOption(it.id, it.name) }.sortedBy { it.name }
        }

    fun setSite(auth: Authentication, id: Long, request: GroupSiteChangeRequest): GroupInfo? =
        checkAccess(auth) {
            val (group, account) = getIfEditor(auth, id) ?: return@checkAccess null
            service.getSite(group)?.let { getManagedSite(account, it.siteId) }
            val site = getManagedSite(account, request.siteId)
            logger.traceAction(auth, AuditAction.GROUP_SITE_CHANGED, id.toString(), request) {
                service.assign(group, site, request.visibleForAll)
                infoService.getInfo(account, group)
            }
        }

    fun removeSite(auth: Authentication, id: Long): GroupInfo? =
        checkAccess(auth) {
            val (group, account) = getIfEditor(auth, id) ?: return@checkAccess null
            val site = service.getSite(group) ?: return@checkAccess infoService.getInfo(account, group)
            getManagedSite(account, site.siteId)
            logger.traceAction(auth, AuditAction.GROUP_SITE_REMOVED, id.toString()) {
                service.revokeSite(group)
                infoService.getInfo(account, group)
            }
        }

    fun update(auth: Authentication, id: Long, request: GroupChangeRequest): Group =
        checkAccess(auth) {
            val (group, account) = getIfEditor(auth, id) ?: return@checkAccess create(auth, request)
            if (request.status != group.status && !memberService.findByAccount(group, account).isModerator() && accessService.hasPermissionSets(group)) {
                throw IllegalAccessException("Only a leader or host can change the status of a group with permissions")
            }
            logger.traceUpdate(auth, request) { service.update(account, group.id, request) }
        }

    fun delete(auth: Authentication, id: Long): Group? =
        checkAccess(auth) {
            val (group, account) = getIf(auth, id, "Only a leader is allowed to do that") { account, group -> memberService.findByAccount(group, account).isLeader() || accessService.isManager(account, group) }
                ?: return@checkAccess null
            logger.traceDelete(auth) { service.delete(account, group.id) }
        }

    fun getMembers(auth: Authentication, id: Long): List<GroupMemberInfo> =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess emptyList()
            if (!memberService.findByAccount(group, account).isActive() && !accessService.canManageMembers(account, group)) {
                throw IllegalAccessException("Only active members can access the members of a group")
            }
            infoService.getMembers(account, group)
        }

    fun getEvents(auth: Authentication, id: Long, pageable: Pageable): Page<GroupEventInfo> =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess Page.empty()
            if (!moduleService.isEnabled(EventModule.KEY)) return@checkAccess Page.empty()
            val events = if (memberService.findByAccount(group, account).isActive()) eventService.getUpcoming(group, pageable) else eventService.getUpcomingHosted(group, pageable)
            events.map { GroupEventInfo.create(it) }
        }

    fun getAnnouncements(auth: Authentication, id: Long, pageable: Pageable): Page<GroupAnnouncementInfo> =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess Page.empty()
            if (!memberService.findByAccount(group, account).isActive()) throw IllegalAccessException("Only active members can access the announcements of a group")
            service.getAnnouncements(group, pageable).map { infoService.getAnnouncementInfo(it) }
        }

    fun addAnnouncement(auth: Authentication, id: Long, request: AnnouncementChangeRequest): GroupAnnouncementInfo? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_ANNOUNCEMENT_ADDED, id.toString(), request) {
                infoService.getAnnouncementInfo(service.addAnnouncement(account, group, request))
            }
        }

    fun removeAnnouncement(auth: Authentication, id: Long, announcementId: Long): GroupAnnouncementInfo? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_ANNOUNCEMENT_REMOVED, id.toString(), announcementId) {
                service.removeAnnouncement(account, group, announcementId)?.let { infoService.getAnnouncementInfo(it) }
            }
        }

    fun join(auth: Authentication, id: Long, request: MemberJoinRequest): Member? =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess null
            if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group $id is not active")
            if (!isRequestAllowed(group, account)) throw InvalidRequestException("Group $id does not accept requests")
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_REQUESTED, id.toString(), request) { memberService.request(account, group, request) }
        }

    fun leave(auth: Authentication, id: Long): Member? =
        checkAccess(auth) {
            val account = accountService.find(auth)
            val group = getReachable(auth, account, id) ?: return@checkAccess null
            val member = memberService.findByAccount(group, account) ?: return@checkAccess null
            if (memberService.isLastLeader(group, member)) throw InvalidRequestException("The last leader cannot leave group $id")
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_LEFT, id.toString()) { memberService.delete(account, member.id) }
        }

    fun updateSharing(auth: Authentication, id: Long, request: MemberSharingRequest): Member? =
        checkAccess(auth) {
            val account = accountService.find(auth)
            val group = getReachable(auth, account, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_SHARING_CHANGED, id.toString(), request) { memberService.updateSharing(account, group, request) }
        }

    fun setAddress(auth: Authentication, id: Long, addressId: Long?): Member? =
        checkAccess(auth) {
            val account = accountService.find(auth)
            val group = getReachable(auth, account, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_ADDRESS_CHANGED, id.toString()) { memberService.updateAddress(account, group, addressId) }
        }

    fun addMember(auth: Authentication, id: Long, request: MemberAddRequest): Member? =
        checkAccess(auth) {
            val (group, account) = getIf(auth, id, "You are not allowed to add members to that group") { account, group -> accessService.canAddMembers(account, group) }
                ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_ADDED, id.toString(), request) {
                memberService.add(account, group, accountService.getOrCreate(account, request.firstName, request.lastName, request.email))
            }
        }

    fun removeMember(auth: Authentication, id: Long, memberId: Long): Member? =
        checkAccess(auth) {
            val (group, account) = getIfMemberManager(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_REMOVED, id.toString(), memberId) { memberService.remove(account, group, memberId) }
        }

    fun confirmMember(auth: Authentication, id: Long, memberId: Long): Member? =
        checkAccess(auth) {
            val (group, account) = getIfMemberManager(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_CONFIRMED, id.toString(), memberId) { memberService.confirm(account, group, memberId) }
        }

    fun rejectMember(auth: Authentication, id: Long, memberId: Long): Member? =
        checkAccess(auth) {
            val (group, account) = getIfMemberManager(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_REJECTED, id.toString(), memberId) { memberService.reject(account, group, memberId) }
        }

    fun getInvitation(auth: Authentication, id: Long): GroupInvitationLink? =
        checkAccess(auth) {
            val (group, _) = getIfMemberManager(auth, id) ?: return@checkAccess null
            invitationService.get(group)?.let { GroupInvitationLink.create(it) }
        }

    fun createInvitation(auth: Authentication, id: Long): GroupInvitationLink? =
        checkAccess(auth) {
            val (group, account) = getIfMemberManager(auth, id) ?: return@checkAccess null
            if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group $id is not active")
            logger.traceAction(auth, AuditAction.GROUP_INVITATION_CREATED, id.toString()) { GroupInvitationLink.create(invitationService.create(account, group)) }
        }

    fun revokeInvitation(auth: Authentication, id: Long) =
        checkAccess(auth) {
            val (group, _) = getIfMemberManager(auth, id) ?: return@checkAccess
            logger.traceAction(auth, AuditAction.GROUP_INVITATION_REVOKED, id.toString()) { invitationService.revoke(group) }
        }

    fun findInvitation(auth: Authentication, token: String): GroupInvitationInfo? {
        val (invitation, group) = invitationService.find(token) ?: return null
        val account = accountService.find(auth)
        val invitedBy = accountService.getById(invitation.accountId)?.let { accountService.getInfo(it).copy(email = "") }
        val site = service.getSite(group)?.let { siteService.get(it.siteId) }
        return GroupInvitationInfo(group.id, group.type, group.title, group.shortText, site?.name, invitedBy, invitation.expires, getInvitationState(auth, account, group))
    }

    fun acceptInvitation(auth: Authentication, token: String): Member? {
        val (_, group) = invitationService.find(token) ?: return null
        val account = accountService.find(auth)
        if (getInvitationState(auth, account, group) == GroupInvitationState.NO_ACCESS) throw IllegalAccessException("You are not allowed to join group ${group.id}")
        return logger.traceAction(auth, AuditAction.GROUP_INVITATION_ACCEPTED, group.id.toString()) { memberService.join(account, group) }
    }

    private fun getInvitationState(auth: Authentication, account: Account, group: Group): GroupInvitationState {
        val members = service.getMembers(group)
        return when {
            !canReadAll(auth) && (group.type == GroupType.HOME || service.getSite(group) == null) -> GroupInvitationState.NO_ACCESS
            members.any { it.accountId == account.id && it.isActive() } -> GroupInvitationState.MEMBER
            group.calculateFreeSeats(members.count { it.isActive() }) == 0 -> GroupInvitationState.FULL
            else -> GroupInvitationState.OPEN
        }
    }

    fun setMemberRole(auth: Authentication, id: Long, memberId: Long, role: MemberRole): Member? =
        checkAccess(auth) {
            val (group, account) = getIfMemberManager(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_ROLE_CHANGED, id.toString(), role) { memberService.updateRole(account, group, memberId, role) }
        }

    fun setMemberResponsibilities(auth: Authentication, id: Long, memberId: Long, responsibilityIds: Set<Long>): Member? =
        checkAccess(auth) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_MEMBER_RESPONSIBILITIES_CHANGED, id.toString(), responsibilityIds) {
                memberService.setResponsibilities(account, group, memberId, responsibilityIds)
            }
        }

    fun addSchedule(auth: Authentication, id: Long, request: ScheduleChangeRequest): Schedule? =
        checkAccess(auth) {
            val (group, account) = getIfEditor(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_SCHEDULE_ADDED, id.toString(), request) {
                scheduleService.create(account, request).also { service.assign(group, it) }
            }
        }

    fun updateSchedule(auth: Authentication, id: Long, scheduleId: Long, request: ScheduleChangeRequest): Schedule? =
        checkAccess(auth) {
            val (group, account) = getIfEditor(auth, id) ?: return@checkAccess null
            val schedule = service.getSchedules(group).find { it.id == scheduleId } ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_SCHEDULE_CHANGED, id.toString(), request) { scheduleService.update(account, schedule.id, request) }
        }

    fun removeSchedule(auth: Authentication, id: Long, scheduleId: Long): Schedule? =
        checkAccess(auth) {
            val (group, account) = getIfEditor(auth, id) ?: return@checkAccess null
            val schedule = service.getSchedules(group).find { it.id == scheduleId } ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_SCHEDULE_REMOVED, id.toString(), scheduleId) {
                service.revoke(group, schedule)
                scheduleService.delete(account, schedule.id)
            }
        }

    fun getChannels(auth: Authentication, id: Long): List<Channel> =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess emptyList()
            service.getChannels(account, group)
        }

    fun addChannel(auth: Authentication, id: Long, request: ChannelChangeRequest): Channel? =
        checkAccess(auth) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_CHANNEL_ADDED, id.toString(), request) {
                channelService.create(account, request).also { service.assign(group, it) }
            }
        }

    fun updateChannel(auth: Authentication, id: Long, channelId: Long, request: ChannelChangeRequest): Channel? =
        checkAccess(auth) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkAccess null
            val channel = service.getChannels(account, group).find { it.id == channelId } ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_CHANNEL_CHANGED, id.toString(), request) { channelService.update(account, channel.id, request) }
        }

    fun removeChannel(auth: Authentication, id: Long, channelId: Long): Channel? =
        checkAccess(auth) {
            val (group, account) = getIfModerator(auth, id) ?: return@checkAccess null
            val channel = service.getChannels(account, group).find { it.id == channelId } ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_CHANNEL_REMOVED, id.toString(), channelId) { channelService.delete(account, channel.id) }
        }

    fun getReferences(auth: Authentication, id: Long): List<GroupReferenceInfo> =
        checkAccess(auth) {
            val (group, account) = getReadable(auth, id) ?: return@checkAccess emptyList()
            service.getReferences(account, group).map { GroupReferenceInfo.create(it) }
        }

    fun addReference(auth: Authentication, id: Long, request: ReferenceChangeRequest): Reference? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_ADDED, id.toString(), request) {
                referenceService.create(account, request).also { service.assign(group, it) }
            }
        }

    fun updateReference(auth: Authentication, id: Long, referenceId: Long, request: ReferenceChangeRequest): Reference? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            val reference = service.getReferences(account, group).find { it.reference.id == referenceId }?.reference ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_CHANGED, id.toString(), request) { referenceService.update(account, reference.id, request) }
        }

    fun setReferencePublished(auth: Authentication, id: Long, referenceId: Long, published: Boolean): GroupReferenceInfo? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            val value = service.getReferences(account, group).find { it.reference.id == referenceId } ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_CHANGED, id.toString(), published) {
                service.setPublished(group, value.reference, published)
                GroupReferenceInfo.create(value.copy(published = published))
            }
        }

    fun sortReferences(auth: Authentication, id: Long, referenceIds: List<Long>): List<GroupReferenceInfo>? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_CHANGED, id.toString(), referenceIds) { service.sortReferences(account, group, referenceIds).map { GroupReferenceInfo.create(it) } }
        }

    fun removeReference(auth: Authentication, id: Long, referenceId: Long): Reference? =
        checkAccess(auth) {
            val (group, account) = getIfLeader(auth, id) ?: return@checkAccess null
            val reference = service.getReferences(account, group).find { it.reference.id == referenceId }?.reference ?: return@checkAccess null
            logger.traceAction(auth, AuditAction.GROUP_REFERENCE_REMOVED, id.toString(), referenceId) { referenceService.delete(account, reference.id) }
        }

    private fun <T> checkAccess(auth: Authentication, function: () -> T): T {
        if (!canReadAll(auth) && accountService.get(auth)?.let { accessService.hasSiteAccess(it) } == true) return function()
        return auth.checkPermission(PERMISSION_READ, function = function)
    }

    private fun canReadAll(auth: Authentication) = PERMISSION_READ in auth.getRealmRoles()

    private fun getManagedSite(account: Account, siteId: Long): Site {
        if (!accessService.isManager(account, siteId)) throw IllegalAccessException("You are not allowed to manage the groups of site $siteId")
        return siteService.get(siteId) ?: throw InvalidRequestException("Cannot find site $siteId")
    }

    private fun getReachable(auth: Authentication, account: Account, id: Long): Group? {
        return service.get(id)?.takeIf { accessService.isReachable(account, it, canReadAll(auth)) }
    }

    private fun getReadable(auth: Authentication, id: Long): Pair<Group, Account>? {
        val group = service.get(id) ?: return null
        val account = accountService.find(auth)
        return if (accessService.isReadable(account, group, canReadAll(auth))) Pair(group, account) else null
    }

    private fun getIfEditor(auth: Authentication, id: Long) =
        getIf(auth, id, "You are not allowed to change that group") { account, group -> memberService.findByAccount(group, account).isModerator() || accessService.isManager(account, group) }

    private fun getIfMemberManager(auth: Authentication, id: Long) =
        getIf(auth, id, "You are not allowed to manage the members of that group") { account, group -> memberService.findByAccount(group, account).isModerator() || accessService.canManageMembers(account, group) }

    private fun getIfModerator(auth: Authentication, id: Long) =
        getIf(auth, id, "You are not allowed to change that group") { account, group -> memberService.findByAccount(group, account).isModerator() }

    private fun getIfLeader(auth: Authentication, id: Long) =
        getIf(auth, id, "Only a leader is allowed to do that") { account, group -> memberService.findByAccount(group, account).isLeader() }

    private fun getIf(auth: Authentication, id: Long, message: String, isAllowed: (Account, Group) -> Boolean): Pair<Group, Account>? {
        val group = service.get(id) ?: return null
        val account = accountService.find(auth)
        if (!accessService.isReachable(account, group, canReadAll(auth)) || !isAllowed(account, group)) throw IllegalAccessException(message)
        return Pair(group, account)
    }

    private fun isRequestAllowed(group: Group, account: Account): Boolean {
        val members = service.getMembers(group)
        if (members.any { it.accountId == account.id && it.status != MemberStatus.INACTIVE }) return true
        return group.calculateAvailability(members.count { it.isActive() }) == GroupAvailability.OPEN
    }

    fun getAreas(auth: Authentication, pageable: Pageable) = checkAccess(auth) { service.getAreas(pageable) }

    fun getArea(auth: Authentication, areaId: Long) = checkAccess(auth) { service.getArea(areaId) }

    fun getProperties(auth: Authentication, pageable: Pageable) = checkAccess(auth) { service.getProperties(pageable) }

    fun getProperty(auth: Authentication, propertyId: Long) = checkAccess(auth) { service.getProperty(propertyId) }

    fun getResponsibilities(auth: Authentication, pageable: Pageable) = checkAccess(auth) { service.getResponsibilities(pageable) }

    fun getResponsibility(auth: Authentication, responsibilityId: Long) = checkAccess(auth) { service.getResponsibility(responsibilityId) }
}
