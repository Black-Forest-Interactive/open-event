package de.sambalmueslie.openevent.core.module.group.task

import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import de.sambalmueslie.openevent.core.module.group.task.db.GroupTaskRelation
import de.sambalmueslie.openevent.core.module.group.task.db.GroupTaskRelationRepository
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class GroupTaskService(
    private val repository: GroupTaskRelationRepository,
    private val responsibilityService: ResponsibilityCrudService,
) {

    companion object {
        private const val MAX_NEEDED = 99
    }

    fun get(groupId: Long): List<GroupTask> {
        return repository.findByGroupIdOrderByPosition(groupId).map { it.convert() }
    }

    @Transactional
    open fun set(group: Group, tasks: List<GroupTask>): List<GroupTask> {
        validate(tasks)
        repository.deleteByGroupId(group.id)
        tasks.forEachIndexed { index, task -> repository.save(GroupTaskRelation(group.id, task.responsibilityId, task.needed, index)) }
        return tasks
    }

    private fun validate(tasks: List<GroupTask>) {
        val responsibilityIds = tasks.map { it.responsibilityId }.toSet()
        if (responsibilityIds.size != tasks.size) throw InvalidRequestException("Tasks must be different")
        if (tasks.any { it.needed !in 1..MAX_NEEDED }) throw InvalidRequestException("Needed is not valid")
        if (responsibilityService.getByIds(responsibilityIds).size != responsibilityIds.size) throw InvalidRequestException("Cannot find all tasks")
    }
}
