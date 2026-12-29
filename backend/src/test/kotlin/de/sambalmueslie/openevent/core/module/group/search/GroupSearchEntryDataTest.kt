package de.sambalmueslie.openevent.core.module.group.search

import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.property.api.Property
import de.sambalmueslie.openevent.core.base.property.api.PropertyType
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalDateTime

class GroupSearchEntryDataTest {

    private fun member(id: Long, role: MemberRole, status: MemberStatus) = Member(id, id * 10, 1, role, status, "", false, false, null, false, LocalDateTime.of(2026, 1, 1, 0, 0))

    private val start = LocalDateTime.of(2026, 12, 22, 19, 30)
    private val data = GroupSearchEntryData.create(
        Group(1, GroupType.HOME, "title", "<b>short</b>", "<p>long</p>", GroupStatus.ACTIVE, 2),
        Area(2, "West", 48.77, 9.18, 500),
        listOf(Schedule(3, start, start.plusHours(2), ScheduleFrequency.WEEKLY)),
        listOf(
            GroupProperty(Property(4, "focus", PropertyType.NUMBER, 1, 5, ""), "5"),
            GroupProperty(Property(5, "open", PropertyType.BOOLEAN, null, null, ""), "true")
        ),
        emptyList(),
        emptyList(),
        listOf(
            member(1, MemberRole.LEADER, MemberStatus.ACTIVE),
            member(2, MemberRole.HOST, MemberStatus.ACTIVE),
            member(3, MemberRole.MEMBER, MemberStatus.REQUESTED),
            member(4, MemberRole.LEADER, MemberStatus.INACTIVE)
        ), null
    )

    @Test
    fun createsSearchableData() {
        assertEquals("short", data.shortText)
        assertEquals(listOf(9.18, 48.77), data.geoPoint)
        assertEquals(DayOfWeek.TUESDAY, data.schedules.single().dayOfWeek)
        assertEquals(19, data.schedules.single().startHour)
        assertEquals(listOf(5, null), data.properties.map { it.numberValue })
    }

    @Test
    fun separatesMembersByRoleAndStatus() {
        assertEquals(setOf(10L), data.leaders)
        assertEquals(setOf(20L), data.hosts)
        assertEquals(setOf(10L, 20L), data.members)
        assertEquals(setOf(30L), data.requests)
        assertEquals(2, data.memberAmount)
    }

    @Test
    fun survivesSerialization() {
        assertEquals(data, Json.decodeFromString<GroupSearchEntryData>(Json.encodeToString(data)))
    }
}
