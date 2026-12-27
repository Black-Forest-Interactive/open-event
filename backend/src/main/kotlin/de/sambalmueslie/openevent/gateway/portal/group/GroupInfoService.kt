package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.address.AddressCrudService
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.schedule.ScheduleCrudService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.net.URLEncoder

@Singleton
class GroupInfoService(
    private val service: GroupCrudService,
    private val memberService: MemberCrudService,
    private val areaService: AreaCrudService,
    private val scheduleService: ScheduleCrudService,
    private val accountService: AccountCrudService,
    private val addressService: AddressCrudService,
    private val timeProvider: TimeProvider,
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
            membership.isModerator(),
            membership.isLeader(),
            group.status == GroupStatus.ACTIVE && availability == GroupAvailability.OPEN && (membership == null || membership.status == MemberStatus.INACTIVE),
            membership != null && !memberService.isLastLeader(group, membership),
            membership.isLeader(),
            membership.isLeader(),
            membership.isLeader(),
        )
    }

    fun getMembers(account: Account, group: Group): List<GroupMemberInfo> {
        val members = service.getMembers(group)
        val membership = members.find { it.accountId == account.id }
        val visible = members.filter { it.status == MemberStatus.ACTIVE || membership.isModerator() || it.accountId == account.id }
        val responsibilities = memberService.getResponsibilities(visible)
        return visible.mapNotNull { getMemberInfo(group, it, membership, responsibilities[it.id] ?: emptyList()) }
    }

    fun getMailInfo(account: Account, group: Group): GroupMailInfo {
        val others = service.getMembers(group).filter { it.isActive() && it.accountId != account.id }
        val emails = others.filter { it.shareEmail }.mapNotNull { getAccountInfo(it)?.email }.filter { it.isNotBlank() }
        val link = if (emails.isEmpty()) null else "mailto:?bcc=" + emails.joinToString(",") { URLEncoder.encode(it, Charsets.UTF_8).replace("%40", "@") }
        return GroupMailInfo(link, emails.size, others.size)
    }

    fun getAnnouncementInfo(announcement: Announcement): GroupAnnouncementInfo {
        val author = accountService.getInfo(announcement.author).copy(email = "")
        return GroupAnnouncementInfo(announcement.id, announcement.subject, announcement.content, author, announcement.timestamp)
    }

    private fun getMemberInfo(group: Group, member: Member, viewer: Member?, responsibilities: List<Responsibility>): GroupMemberInfo? {
        val self = member.id == viewer?.id
        val account = accountService.get(member.accountId) ?: return null
        val info = accountService.getInfo(account)
        val profile = accountService.getProfile(account)
        val contact = if (self || member.sharePhone) profile else null
        val birthday = if (self || member.shareBirthday) profile?.dateOfBirth else null
        return GroupMemberInfo(
            member.id,
            if (self || member.shareEmail) info else info.copy(email = ""),
            member.role,
            member.status,
            if (self || viewer.isModerator()) member.note else "",
            contact?.phone ?: "",
            contact?.mobile ?: "",
            member.created,
            birthday?.withYear(BIRTHDAY_YEAR),
            getMeetingPlace(account, member),
            responsibilities,
            viewer.isLeader() && member.isActive() && !memberService.isLastLeader(group, member),
            viewer.isModerator() && member.isActive(),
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
