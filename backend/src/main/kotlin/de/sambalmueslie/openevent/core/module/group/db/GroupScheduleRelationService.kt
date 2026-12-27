package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.base.schedule.db.ScheduleStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import jakarta.inject.Singleton

@Singleton
class GroupScheduleRelationService(
    private val repository: GroupScheduleRelationRepository,
    private val storage: ScheduleStorage,
) {

    fun assign(group: Group, schedule: Schedule) {
        if (repository.existsByGroupIdAndScheduleId(group.id, schedule.id)) return
        repository.save(GroupScheduleRelation(group.id, schedule.id))
    }

    fun revoke(group: Group, schedule: Schedule) {
        repository.deleteByGroupIdAndScheduleId(group.id, schedule.id)
    }

    fun get(group: Group): List<Schedule> {
        val scheduleIds = repository.findByGroupId(group.id).map { it.scheduleId }.toSet()
        return storage.getByIds(scheduleIds)
    }

    fun getGroupIds(schedule: Schedule): Set<Long> {
        return repository.findByScheduleId(schedule.id).map { it.groupId }.toSet()
    }

    fun delete(data: GroupData) {
        repository.deleteByGroupId(data.id)
    }
}
