package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.account.api.AccountInfo
import de.sambalmueslie.openevent.core.area.api.Area
import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.category.api.Category
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.group.api.GroupProperty
import de.sambalmueslie.openevent.core.member.api.Member
import de.sambalmueslie.openevent.core.schedule.api.Schedule
import de.sambalmueslie.openevent.core.schedule.api.ScheduleOccurrence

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
    val canChangeReferences: Boolean,
)
