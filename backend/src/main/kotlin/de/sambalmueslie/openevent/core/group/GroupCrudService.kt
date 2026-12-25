package de.sambalmueslie.openevent.core.group

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.area.db.AreaStorage
import de.sambalmueslie.openevent.core.audience.AudienceCrudService
import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.category.CategoryCrudService
import de.sambalmueslie.openevent.core.category.api.Category
import de.sambalmueslie.openevent.core.channel.api.Channel
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.group.api.GroupProperty
import de.sambalmueslie.openevent.core.group.db.GroupStorage
import de.sambalmueslie.openevent.core.member.MemberCrudService
import de.sambalmueslie.openevent.core.member.api.Member
import de.sambalmueslie.openevent.core.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.member.api.MemberRole
import de.sambalmueslie.openevent.core.member.api.MemberStatus
import de.sambalmueslie.openevent.core.property.PropertyCrudService
import de.sambalmueslie.openevent.core.schedule.api.Schedule
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class GroupCrudService(
    private val storage: GroupStorage,
    private val areaStorage: AreaStorage,
    private val memberService: MemberCrudService,
    private val categoryService: CategoryCrudService,
    private val audienceService: AudienceCrudService,
    private val propertyService: PropertyCrudService,
) : BaseCrudService<Long, Group, GroupChangeRequest, GroupChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(GroupCrudService::class.java)
        private val LEADER_REQUEST = MemberChangeRequest(MemberRole.LEADER, MemberStatus.ACTIVE, "", false, false, null)
    }

    override fun create(actor: Account, request: GroupChangeRequest, properties: Map<String, Any>): Group {
        isValid(request)
        val result = storage.create(request, properties)
        setRelations(result, request)
        memberService.create(actor, result, actor, LEADER_REQUEST)
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: GroupChangeRequest): Group {
        if (storage.get(id) == null) return create(actor, request, emptyMap())
        isValid(request)
        val result = storage.update(id, request)
        setRelations(result, request)
        notifyUpdated(actor, result)
        return result
    }

    private fun setRelations(group: Group, request: GroupChangeRequest) {
        storage.setCategories(group, categoryService.getByIds(request.categoryIds))
        storage.setAudiences(group, audienceService.getByIds(request.audienceIds))
        storage.setProperties(group, request.properties)
    }

    fun getCategories(group: Group): List<Category> {
        return storage.getCategories(group)
    }

    fun getAudiences(group: Group): List<Audience> {
        return storage.getAudiences(group)
    }

    fun getProperties(group: Group): List<GroupProperty> {
        return storage.getProperties(group)
    }

    fun assign(group: Group, schedule: Schedule) {
        storage.assign(group, schedule)
    }

    fun revoke(group: Group, schedule: Schedule) {
        storage.revoke(group, schedule)
    }

    fun getSchedules(group: Group): List<Schedule> {
        return storage.getSchedules(group)
    }

    fun assign(group: Group, channel: Channel) {
        storage.assign(group, channel)
    }

    fun revoke(group: Group, channel: Channel) {
        storage.revoke(group, channel)
    }

    fun getChannels(actor: Account, group: Group): List<Channel> {
        if (memberService.findByAccount(group, actor)?.status != MemberStatus.ACTIVE) {
            throw IllegalAccessException("Only active members can access the channels of a group")
        }
        return storage.getChannels(group)
    }

    fun getMembers(group: Group): List<Member> {
        return memberService.get(group)
    }

    override fun delete(actor: Account, id: Long): Group? {
        val group = storage.get(id) ?: return null
        memberService.deleteByGroup(actor, group)
        return super.delete(actor, id)
    }

    override fun isValid(request: GroupChangeRequest) {
        if (request.title.isBlank()) throw InvalidRequestException("Title cannot be blank")
        if (areaStorage.get(request.areaId) == null) throw InvalidRequestException("Cannot find area ${request.areaId}")
        propertyService.validateValues(request.properties)
    }
}
