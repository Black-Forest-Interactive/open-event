package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupReference
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.api.GroupSite
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.SiteGroup
import de.sambalmueslie.openevent.core.module.group.appointment.db.GroupAppointmentRelationService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class GroupStorageService(
    private val repository: GroupRepository,
    private val converter: GroupConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
    private val scheduleRelationService: GroupScheduleRelationService,
    private val categoryRelationService: GroupCategoryRelationService,
    private val audienceRelationService: GroupAudienceRelationService,
    private val channelRelationService: GroupChannelRelationService,
    private val referenceRelationService: GroupReferenceRelationService,
    private val propertyRelationService: GroupPropertyRelationService,
    private val announcementRelationService: GroupAnnouncementRelationService,
    private val permissionSetRelationService: GroupPermissionSetRelationService,
    private val siteRelationService: GroupSiteRelationService,
    private val appointmentRelationService: GroupAppointmentRelationService,
) : BaseStorageService<Long, Group, GroupChangeRequest, GroupData>(repository, converter, cacheService, Group::class, logger), GroupStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(GroupStorageService::class.java)
    }

    override fun resetCache() {
        invalidateAll()
    }

    override fun createData(request: GroupChangeRequest, properties: Map<String, Any>): GroupData {
        return GroupData.create(request, timeProvider.now())
    }

    override fun updateData(data: GroupData, request: GroupChangeRequest): GroupData {
        return data.update(request, timeProvider.now())
    }

    override fun getByStatus(status: GroupStatus, pageable: Pageable): Page<Group> {
        return repository.findByStatus(status, pageable).let { converter.convert(it) }
    }

    override fun getByStatusIn(status: GroupStatus, ids: Set<Long>, pageable: Pageable): Page<Group> {
        if (ids.isEmpty()) return Page.of(emptyList(), pageable, 0)
        return repository.findByStatusAndIdIn(status, ids, pageable).let { converter.convert(it) }
    }

    override fun getByStatusNotIn(status: GroupStatus, ids: Set<Long>, pageable: Pageable): Page<Group> {
        if (ids.isEmpty()) return getByStatus(status, pageable)
        return repository.findByStatusAndIdNotIn(status, ids, pageable).let { converter.convert(it) }
    }

    override fun getByArea(areaId: Long): List<Group> {
        return repository.findByAreaId(areaId).let { converter.convert(it) }
    }

    override fun getBySchedule(schedule: Schedule): List<Group> {
        return getByIds(scheduleRelationService.getGroupIds(schedule))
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

    override fun hasChannels(group: Group): Boolean {
        return channelRelationService.exists(group)
    }

    override fun getChannels(group: Group): List<Channel> {
        return channelRelationService.get(group)
    }

    override fun assign(group: Group, reference: Reference) {
        referenceRelationService.assign(group, reference)
    }

    override fun revoke(group: Group, reference: Reference) {
        referenceRelationService.revoke(group, reference)
    }

    override fun getReferences(group: Group): List<GroupReference> {
        return referenceRelationService.get(group)
    }

    override fun setPublished(group: Group, reference: Reference, published: Boolean) {
        referenceRelationService.setPublished(group, reference, published)
    }

    override fun sortReferences(group: Group, referenceIds: List<Long>) {
        referenceRelationService.sort(group, referenceIds)
    }

    override fun assign(group: Group, permissionSet: PermissionSet) {
        permissionSetRelationService.assign(group, permissionSet)
    }

    override fun revoke(group: Group, permissionSet: PermissionSet) {
        permissionSetRelationService.revoke(group, permissionSet)
    }

    override fun getByPermissionSet(permissionSet: PermissionSet): List<Group> {
        return getByIds(permissionSetRelationService.getGroupIds(permissionSet)).sortedBy { it.id }
    }

    override fun getPermissionSets(groups: List<Group>): List<PermissionSet> {
        return permissionSetRelationService.get(groups)
    }

    override fun assign(group: Group, site: Site, visibleForAll: Boolean) {
        siteRelationService.assign(group, site, visibleForAll)
    }

    override fun revokeSite(group: Group) {
        siteRelationService.revoke(group)
    }

    override fun getSite(group: Group): GroupSite? {
        return siteRelationService.get(group)
    }

    override fun getSites(): Map<Long, GroupSite> {
        return siteRelationService.getAll()
    }

    override fun getBySite(site: Site): List<SiteGroup> {
        val relations = siteRelationService.get(site)
        return getByIds(relations.keys).sortedBy { it.id }.map { SiteGroup(it, relations.getValue(it.id).visibleForAll) }
    }

    override fun add(group: Group, announcement: Announcement) {
        announcementRelationService.assign(group, announcement)
    }

    override fun remove(group: Group, announcement: Announcement) {
        announcementRelationService.revoke(group, announcement)
    }

    override fun isAssigned(group: Group, announcement: Announcement): Boolean {
        return announcementRelationService.isAssigned(group, announcement)
    }

    override fun getAnnouncements(group: Group, pageable: Pageable): Page<Announcement> {
        return announcementRelationService.get(group, pageable)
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
        referenceRelationService.delete(data)
        propertyRelationService.delete(data)
        announcementRelationService.delete(data)
        permissionSetRelationService.delete(data)
        siteRelationService.delete(data)
        appointmentRelationService.delete(data)
    }
}
