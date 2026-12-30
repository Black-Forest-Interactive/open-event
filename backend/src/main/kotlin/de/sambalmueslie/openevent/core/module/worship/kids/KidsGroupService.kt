package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.task.GroupTaskService
import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroupChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsGroupData
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsGroupRepository
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class KidsGroupService(
    private val repository: KidsGroupRepository,
    private val taskService: GroupTaskService,
    private val groupService: GroupCrudService,
    private val roomService: RoomCrudService,
) {

    companion object {
        private const val MAX_AGE = 99
    }

    fun get(group: Group): KidsGroup? {
        if (group.type != GroupType.KIDS) return null
        return repository.findByGroupId(group.id)?.let { convert(it) }
    }

    fun getAll(): List<KidsGroup> {
        return repository.findAll().map { convert(it) }.sortedWith(compareBy({ it.minAge }, { it.maxAge }, { it.groupId }))
    }

    @Transactional
    open fun update(group: Group, request: KidsGroupChangeRequest): KidsGroup {
        validate(group, request)
        taskService.set(group, request.responsibilityIds.map { GroupTask(it) })
        val data = KidsGroupData(group.id, request.minAge, request.maxAge, request.roomId)
        if (repository.findByGroupId(group.id) == null) repository.save(data) else repository.update(data)
        return data.convert(request.responsibilityIds)
    }

    private fun convert(data: KidsGroupData): KidsGroup {
        return data.convert(taskService.get(data.groupId).map { it.responsibilityId })
    }

    private fun validate(group: Group, request: KidsGroupChangeRequest) {
        if (group.type != GroupType.KIDS) throw InvalidRequestException("Group ${group.id} is not an age group")
        if (request.minAge < 0 || request.maxAge > MAX_AGE || request.minAge > request.maxAge) throw InvalidRequestException("Age is not valid")
        if (request.roomId == null) return
        val room = roomService.get(request.roomId) ?: throw InvalidRequestException("Cannot find room ${request.roomId}")
        if (room.siteId != groupService.getSite(group)?.siteId) throw InvalidRequestException("Room ${room.id} does not belong to the site of the group")
    }
}
