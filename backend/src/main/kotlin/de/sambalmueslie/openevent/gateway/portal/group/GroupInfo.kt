package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class GroupInfo(
    val group: Group,
    val area: Area?,
    val categories: List<Category>,
    val audiences: List<Audience>,
    val properties: List<GroupProperty>,
    val schedules: List<Schedule>,
    val next: List<ScheduleOccurrence>,
    val leaders: List<AccountInfo>,
    val memberCount: Int,
    val availability: GroupAvailability,
    val freeSeats: Int?,
    val membership: Member?,
    val hasChannels: Boolean,
    val canEdit: Boolean,
    val canDelete: Boolean,
    val canJoin: Boolean,
    val canLeave: Boolean,
    val canWriteAnnouncements: Boolean,
    val canMailMembers: Boolean,
    val canAddMembers: Boolean,
    val canChangeReferences: Boolean,
    val canChangeChannels: Boolean,
    val canManageMembers: Boolean,
    val site: GroupSiteInfo?,
)
