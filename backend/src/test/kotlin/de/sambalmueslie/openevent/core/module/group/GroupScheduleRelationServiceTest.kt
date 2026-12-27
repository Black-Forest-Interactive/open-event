package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.api.ScheduleFrequency
import de.sambalmueslie.openevent.core.base.schedule.db.ScheduleStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.db.GroupScheduleRelation
import de.sambalmueslie.openevent.core.module.group.db.GroupScheduleRelationRepository
import de.sambalmueslie.openevent.core.module.group.db.GroupScheduleRelationService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class GroupScheduleRelationServiceTest {

    private val repository = mockk<GroupScheduleRelationRepository>()
    private val storage = mockk<ScheduleStorage>()
    private val service = GroupScheduleRelationService(repository, storage)

    private val start = LocalDateTime.of(2026, 1, 6, 19, 30)
    private val group = Group(1, GroupType.HOME, "title", "", "", GroupStatus.ACTIVE, 5)
    private val schedule = Schedule(3, start, start.plusHours(2), ScheduleFrequency.WEEKLY)
    private val relation = GroupScheduleRelation(1, 3)

    @Test
    fun scheduleIsAssignedOnlyOnce() {
        every { repository.save(relation) } returns relation
        every { repository.existsByGroupIdAndScheduleId(1, 3) } returnsMany listOf(false, true)

        service.assign(group, schedule)
        service.assign(group, schedule)

        verify(exactly = 1) { repository.save(relation) }
    }

    @Test
    fun getReturnsAssignedSchedules() {
        every { repository.findByGroupId(1) } returns listOf(relation)
        every { storage.getByIds(setOf(3L)) } returns listOf(schedule)

        assertEquals(listOf(schedule), service.get(group))
    }
}
