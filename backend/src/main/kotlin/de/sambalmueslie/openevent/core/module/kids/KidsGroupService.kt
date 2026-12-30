package de.sambalmueslie.openevent.core.module.kids

import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.kids.api.KidsGroupChangeRequest
import de.sambalmueslie.openevent.core.module.kids.db.KidsGroupData
import de.sambalmueslie.openevent.core.module.kids.db.KidsGroupRepository
import de.sambalmueslie.openevent.core.module.kids.db.KidsGroupTaskRelation
import de.sambalmueslie.openevent.core.module.kids.db.KidsGroupTaskRelationRepository
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class KidsGroupService(
    private val repository: KidsGroupRepository,
    private val taskRepository: KidsGroupTaskRelationRepository,
    private val groupService: GroupCrudService,
    private val roomService: RoomCrudService,
    private val responsibilityService: ResponsibilityCrudService,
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
        val data = KidsGroupData(group.id, request.minAge, request.maxAge, request.roomId)
        if (repository.findByGroupId(group.id) == null) repository.save(data) else repository.update(data)
        taskRepository.deleteByGroupId(group.id)
        request.responsibilityIds.forEachIndexed { index, id -> taskRepository.save(KidsGroupTaskRelation(group.id, id, index)) }
        return data.convert(request.responsibilityIds)
    }

    private fun convert(data: KidsGroupData): KidsGroup {
        return data.convert(taskRepository.findByGroupIdOrderByPosition(data.groupId).map { it.responsibilityId })
    }

    private fun validate(group: Group, request: KidsGroupChangeRequest) {
        if (group.type != GroupType.KIDS) throw InvalidRequestException("Group ${group.id} is not an age group")
        if (request.minAge < 0 || request.maxAge > MAX_AGE || request.minAge > request.maxAge) throw InvalidRequestException("Age is not valid")
        val responsibilityIds = request.responsibilityIds.toSet()
        if (responsibilityIds.size != request.responsibilityIds.size) throw InvalidRequestException("Tasks must be different")
        if (responsibilityService.getByIds(responsibilityIds).size != responsibilityIds.size) throw InvalidRequestException("Cannot find all tasks")
        if (request.roomId == null) return
        val room = roomService.get(request.roomId) ?: throw InvalidRequestException("Cannot find room ${request.roomId}")
        if (room.siteId != groupService.getSite(group)?.siteId) throw InvalidRequestException("Room ${room.id} does not belong to the site of the group")
    }
}
