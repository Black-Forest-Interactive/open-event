package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton

@Singleton
class GroupInfoService(
    private val service: GroupCrudService,
    private val memberService: MemberCrudService,
    private val areaService: AreaCrudService,
    private val scheduleService: ScheduleCrudService,
    private val accountService: AccountCrudService,
    private val addressService: AddressCrudService,
    private val timeProvider: TimeProvider,
    private val accessService: GroupAccessService,
    private val siteService: SiteCrudService,
) {
    companion object {
        private const val NEXT_OCCURRENCES = 3
        private const val BIRTHDAY_YEAR = 2000
    }

    fun getInfo(account: Account, group: Group): GroupInfo {
        val members = service.getMembers(group)
        val active = members.filter { it.status == MemberStatus.ACTIVE }
        val membership = members.find { it.accountId == account.id }
        val schedules = service.getSchedules(group)
        val availability = group.calculateAvailability(active.size)
        val now = timeProvider.now()
        val manager = accessService.isManager(account, group)

        return GroupInfo(
            group,
            areaService.get(group.areaId),
            service.getCategories(group),
            service.getAudiences(group),
            service.getProperties(group),
            schedules,
            schedules.flatMap { scheduleService.getNext(it, now, NEXT_OCCURRENCES) }.sortedBy { it.start }.take(NEXT_OCCURRENCES),
            active.filter { it.role == MemberRole.LEADER }.mapNotNull { getAccountInfo(it) }.map { it.copy(email = "") },
            active.size,
            availability,
            group.calculateFreeSeats(active.size),
            membership,
            service.hasChannels(group),
            membership.isModerator() || manager,
            membership.isLeader() || manager,
            group.status == GroupStatus.ACTIVE && availability == GroupAvailability.OPEN && (membership == null || membership.status == MemberStatus.INACTIVE),
            membership != null && !memberService.isLastLeader(group, membership),
            membership.isLeader(),
            accessService.canMail(account, group),
            accessService.canAddMembers(account, group),
            membership.isLeader(),
            membership.isModerator(),
            membership.isModerator() || accessService.canManageMembers(account, group),
            getSiteInfo(group, manager),
        )
    }

    private fun getSiteInfo(group: Group, manager: Boolean): GroupSiteInfo? {
        val relation = service.getSite(group) ?: return null
        val site = siteService.get(relation.siteId) ?: return null
        return GroupSiteInfo(site.id, site.name, relation.visibleForAll, manager)
    }

    fun getMembers(account: Account, group: Group): List<GroupMemberInfo> {
        val members = service.getMembers(group)
        val membership = members.find { it.accountId == account.id }
        val manager = accessService.canManageMembers(account, group)
        val visible = members.filter { it.status == MemberStatus.ACTIVE || membership.isModerator() || manager || it.accountId == account.id }
        val responsibilities = memberService.getResponsibilities(visible)
        return visible.mapNotNull { getMemberInfo(group, it, membership, manager, responsibilities[it.id] ?: emptyList()) }
    }

    fun getAnnouncementInfo(announcement: Announcement): GroupAnnouncementInfo {
        val author = accountService.getInfo(announcement.author).copy(email = "")
        return GroupAnnouncementInfo(announcement.id, announcement.subject, announcement.content, author, announcement.timestamp)
    }

    private fun getMemberInfo(group: Group, member: Member, viewer: Member?, manager: Boolean, responsibilities: List<Responsibility>): GroupMemberInfo? {
        val self = member.id == viewer?.id
        val shared = viewer.isActive()
        val account = accountService.get(member.accountId) ?: return null
        val info = accountService.getInfo(account)
        val profile = accountService.getProfile(account)
        val contact = if (self || shared && member.sharePhone) profile else null
        val birthday = if (self || shared && member.shareBirthday) profile?.dateOfBirth else null
        return GroupMemberInfo(
            member.id,
            if (self || shared && member.shareEmail) info else info.copy(email = ""),
            member.role,
            member.status,
            if (self || viewer.isModerator() || manager) member.note else "",
            contact?.phone ?: "",
            contact?.mobile ?: "",
            member.created,
            birthday?.withYear(BIRTHDAY_YEAR),
            if (self || shared) getMeetingPlace(account, member) else null,
            responsibilities,
            (viewer.isLeader() || manager) && member.isActive() && !memberService.isLastLeader(group, member),
            viewer.isModerator() && member.isActive(),
            !self && member.isActive() && (viewer.isLeader() || manager || viewer.isModerator() && member.role == MemberRole.MEMBER) && !memberService.isLastLeader(group, member),
            (viewer.isModerator() || manager) && account.externalId == null,
        )
    }

    private fun getMeetingPlace(account: Account, member: Member): GroupMeetingPlace? {
        if (!member.isActive()) return null
        val addressId = member.addressId ?: return null
        return addressService.getForAccount(account, addressId)?.let { GroupMeetingPlace.create(it) }
    }

    private fun getAccountInfo(member: Member): AccountInfo? {
        return accountService.get(member.accountId)?.let { accountService.getInfo(it) }
    }
}

fun Member?.isActive(): Boolean = this?.status == MemberStatus.ACTIVE

fun Member?.isModerator(): Boolean = this != null && status == MemberStatus.ACTIVE && role != MemberRole.MEMBER

fun Member?.isLeader(): Boolean = this != null && status == MemberStatus.ACTIVE && role == MemberRole.LEADER
