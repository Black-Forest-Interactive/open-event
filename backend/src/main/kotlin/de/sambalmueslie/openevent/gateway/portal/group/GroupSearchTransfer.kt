package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchEntry
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchEntryProperty
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchResponse
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.search.api.SearchResponse
import io.micronaut.data.model.Page

data class GroupSearchResponseTransfer(
    override val result: Page<GroupSearchEntryTransfer>
) : SearchResponse<GroupSearchEntryTransfer> {
    companion object {
        fun create(account: Account, response: GroupSearchResponse, managedSiteIds: Set<Long>) =
            GroupSearchResponseTransfer(response.result.map { GroupSearchEntryTransfer.create(account, it, managedSiteIds) })
    }
}

data class GroupSearchEntryTransfer(
    val id: String,
    val type: GroupType,
    val title: String,
    val shortText: String,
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
    val memberAmount: Int,
    val requestAmount: Int,
    val availability: GroupAvailability,
    val freeSeats: Int?,

    val member: Boolean,
    val requested: Boolean,
    val canEdit: Boolean,
    val siteId: Long?,
) {
    companion object {
        fun create(account: Account, entry: GroupSearchEntry, managedSiteIds: Set<Long>): GroupSearchEntryTransfer {
            val moderator = (entry.leaders + entry.hosts).any { it.id == account.id }
            return GroupSearchEntryTransfer(
                entry.id,
                entry.type,
                entry.title,
                entry.shortText,
                entry.status,

                entry.areaId,
                entry.areaName,
                entry.areaRadius,
                entry.lat,
                entry.lon,

                entry.schedules,
                entry.next,
                entry.properties,
                entry.categories,
                entry.audiences,

                entry.leaders.map { it.copy(email = "") },
                entry.members.size,
                if (moderator) entry.requests.size else 0,
                entry.availability,
                entry.freeSeats,

                account.id in entry.members,
                account.id in entry.requests,
                moderator || entry.siteId in managedSiteIds,
                entry.siteId,
            )
        }
    }
}
