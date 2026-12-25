package de.sambalmueslie.openevent.core.group.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.category.api.Category
import de.sambalmueslie.openevent.core.channel.api.Channel
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.group.api.GroupProperty
import de.sambalmueslie.openevent.core.schedule.api.Schedule
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class GroupStorageService(
    private val repository: GroupRepository,
    converter: GroupConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
    private val scheduleRelationService: GroupScheduleRelationService,
    private val categoryRelationService: GroupCategoryRelationService,
    private val audienceRelationService: GroupAudienceRelationService,
    private val channelRelationService: GroupChannelRelationService,
    private val propertyRelationService: GroupPropertyRelationService,
) : BaseStorageService<Long, Group, GroupChangeRequest, GroupData>(repository, converter, cacheService, Group::class, logger), GroupStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(GroupStorageService::class.java)
    }

    override fun createData(request: GroupChangeRequest, properties: Map<String, Any>): GroupData {
        return GroupData.create(request, timeProvider.now())
    }

    override fun updateData(data: GroupData, request: GroupChangeRequest): GroupData {
        return data.update(request, timeProvider.now())
    }

    override fun existsByArea(areaId: Long): Boolean {
        return repository.existsByAreaId(areaId)
    }

    override fun assign(group: Group, schedule: Schedule) {
        scheduleRelationService.assign(group, schedule)
    }

    override fun revoke(group: Group, schedule: Schedule) {
        scheduleRelationService.revoke(group, schedule)
    }

    override fun getSchedules(group: Group): List<Schedule> {
        return scheduleRelationService.get(group)
    }

    override fun assign(group: Group, channel: Channel) {
        channelRelationService.assign(group, channel)
    }

    override fun revoke(group: Group, channel: Channel) {
        channelRelationService.revoke(group, channel)
    }

    override fun getChannels(group: Group): List<Channel> {
        return channelRelationService.get(group)
    }

    override fun setCategories(group: Group, categories: List<Category>) {
        categoryRelationService.set(group, categories)
    }

    override fun getCategories(group: Group): List<Category> {
        return categoryRelationService.get(group)
    }

    override fun setAudiences(group: Group, audiences: List<Audience>) {
        audienceRelationService.set(group, audiences)
    }

    override fun getAudiences(group: Group): List<Audience> {
        return audienceRelationService.get(group)
    }

    override fun existsByProperty(propertyId: Long): Boolean {
        return propertyRelationService.exists(propertyId)
    }

    override fun setProperties(group: Group, values: Map<Long, String>) {
        propertyRelationService.set(group, values)
    }

    override fun getProperties(group: Group): List<GroupProperty> {
        return propertyRelationService.get(group)
    }

    override fun deleteDependencies(data: GroupData) {
        scheduleRelationService.delete(data)
        categoryRelationService.delete(data)
        audienceRelationService.delete(data)
        channelRelationService.delete(data)
        propertyRelationService.delete(data)
    }
}
