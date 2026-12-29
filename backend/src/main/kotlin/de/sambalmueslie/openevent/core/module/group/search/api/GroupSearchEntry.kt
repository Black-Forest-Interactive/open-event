package de.sambalmueslie.openevent.core.module.group.search.api

import de.sambalmueslie.openevent.core.base.property.api.PropertyType
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class GroupSearchEntry(
    val id: String,
    val type: GroupType,
    val title: String,
    val shortText: String,
    val longText: String,
    val status: GroupStatus,

    val areaId: Long,
    val areaName: String,
    val areaRadius: Int,
    val lat: Double,
    val lon: Double,

    val schedules: List<Schedule>,
    val next: ScheduleOccurrence?,
    val properties: List<GroupSearchEntryProperty>,
    val categories: Set<String>,
    val audiences: Set<String>,

    val leaders: List<AccountInfo>,
    val hosts: List<AccountInfo>,
    val members: Set<Long>,
    val requests: Set<Long>,
    val availability: GroupAvailability,
    val freeSeats: Int?,
    val siteId: Long? = null,
)

data class GroupSearchEntryProperty(
    val id: Long,
    val name: String,
    val type: PropertyType,
    val value: String,
)
