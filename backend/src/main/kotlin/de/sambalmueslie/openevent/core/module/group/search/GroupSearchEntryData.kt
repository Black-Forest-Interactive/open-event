package de.sambalmueslie.openevent.core.module.group.search

import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleOccurrence
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.api.GroupSite
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchEntry
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import kotlinx.serialization.Serializable
import org.jsoup.Jsoup

@Serializable
data class GroupSearchEntryData(
    var id: String,
    var type: GroupType,
    var title: String,
    var shortText: String,
    var longText: String,
    var status: GroupStatus,

    var areaId: Long,
    var areaName: String?,
    var areaRadius: Int?,
    var geoPoint: List<Double>,
    var lat: Double?,
    var lon: Double?,

    var schedules: List<GroupScheduleSearchEntryData>,
    var properties: List<GroupPropertySearchEntryData>,
    var categories: Set<String>,
    var audiences: Set<String>,

    var leaders: Set<Long>,
    var hosts: Set<Long>,
    var members: Set<Long>,
    var requests: Set<Long>,
    var memberAmount: Int,
    var availability: GroupAvailability = GroupAvailability.OPEN,
    var freeSeats: Int? = null,
    var siteId: Long? = null,
    var visibleForAll: Boolean = false,
) {

    fun convert(leaderInfos: List<AccountInfo>, hostInfos: List<AccountInfo>, next: ScheduleOccurrence?): GroupSearchEntry {
        return GroupSearchEntry(
            id,
            type,
            title,
            shortText,
            longText,
            status,

            areaId,
            areaName ?: "",
            areaRadius ?: 0,
            lat ?: 0.0,
            lon ?: 0.0,

            schedules.map { it.convert() },
            next,
            properties.map { it.convert() },
            categories,
            audiences,

            leaderInfos,
            hostInfos,
            members,
            requests,
            availability,
            freeSeats,
            siteId,
        )
    }

    companion object {
        fun create(
            group: Group,
            area: Area?,
            schedules: List<Schedule>,
            properties: List<GroupProperty>,
            categories: List<Category>,
            audiences: List<Audience>,
            members: List<Member>,
            site: GroupSite?,
        ): GroupSearchEntryData {
            val active = members.filter { it.status == MemberStatus.ACTIVE }

            return GroupSearchEntryData(
                group.id.toString(),
                group.type,
                group.title,
                Jsoup.parse(group.shortText).text(),
                Jsoup.parse(group.longText).text(),
                group.status,

                group.areaId,
                area?.name,
                area?.radius,
                area?.let { listOf(it.lon, it.lat) } ?: emptyList(),
                area?.lat,
                area?.lon,

                schedules.map { GroupScheduleSearchEntryData.create(it) },
                properties.map { GroupPropertySearchEntryData.create(it) },
                categories.map { it.name }.toSet(),
                audiences.map { it.name }.toSet(),

                active.filter { it.role == MemberRole.LEADER }.map { it.accountId }.toSet(),
                active.filter { it.role == MemberRole.HOST }.map { it.accountId }.toSet(),
                active.map { it.accountId }.toSet(),
                members.filter { it.status == MemberStatus.REQUESTED }.map { it.accountId }.toSet(),
                active.size,
                group.calculateAvailability(active.size),
                group.calculateFreeSeats(active.size),
                site?.siteId,
                site?.visibleForAll ?: false,
            )
        }
    }
}
