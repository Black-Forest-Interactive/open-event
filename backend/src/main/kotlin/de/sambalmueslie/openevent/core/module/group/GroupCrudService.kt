package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.announcement.AnnouncementCrudService
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest
import de.sambalmueslie.openevent.core.base.area.AreaCrudService
import de.sambalmueslie.openevent.core.base.area.api.Area
import de.sambalmueslie.openevent.core.base.area.api.AreaChangeRequest
import de.sambalmueslie.openevent.core.base.audience.AudienceCrudService
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.CategoryCrudService
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.property.PropertyCrudService
import de.sambalmueslie.openevent.core.base.property.api.Property
import de.sambalmueslie.openevent.core.base.property.api.PropertyChangeRequest
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.responsibility.api.ResponsibilityChangeRequest
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.api.GroupSite
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.SiteGroup
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class GroupCrudService(
    private val storage: GroupStorage,
    private val areaService: AreaCrudService,
    private val memberService: MemberCrudService,
    private val categoryService: CategoryCrudService,
    private val audienceService: AudienceCrudService,
    private val propertyService: PropertyCrudService,
    private val announcementService: AnnouncementCrudService,
    private val eventService: EventCrudService,
    private val responsibilityService: ResponsibilityCrudService,
    private val permissionService: GroupPermissionService,
) : BaseCrudService<Long, Group, GroupChangeRequest, GroupChangeListener>(storage) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(GroupCrudService::class.java)
        private val LEADER_REQUEST = MemberChangeRequest(MemberRole.LEADER, MemberStatus.ACTIVE, "", false, false, null)
    }

    override fun create(actor: Account, request: GroupChangeRequest, properties: Map<String, Any>): Group {
        return create(actor, request, properties, null)
    }

    fun create(actor: Account, site: Site, request: GroupChangeRequest): Group {
        return create(actor, request, emptyMap(), site)
    }

    private fun create(actor: Account, request: GroupChangeRequest, properties: Map<String, Any>, site: Site?): Group {
        isValid(request)
        val result = storage.create(request, properties)
        if (site != null) storage.assign(result, site, false)
        setRelations(result, request)
        memberService.create(actor, result, actor, LEADER_REQUEST)
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: GroupChangeRequest): Group {
        val existing = storage.get(id) ?: return create(actor, request, emptyMap())
        isValid(request)
        val result = if (existing.status == request.status) storage.update(id, request) else syncMembers(existing) { storage.update(id, request) }
        setRelations(result, request)
        notifyUpdated(actor, result)
        return result
    }

    private fun setRelations(group: Group, request: GroupChangeRequest) {
        storage.setCategories(group, categoryService.getByIds(request.categoryIds))
        storage.setAudiences(group, audienceService.getByIds(request.audienceIds))
        storage.setProperties(group, request.properties)
    }

    fun getByArea(area: Area): List<Group> {
        return storage.getByArea(area.id)
    }

    fun getBySchedule(schedule: Schedule): List<Group> {
        return storage.getBySchedule(schedule)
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
        notify { it.handleSchedulesChanged(group) }
    }

    fun revoke(group: Group, schedule: Schedule) {
        storage.revoke(group, schedule)
        notify { it.handleSchedulesChanged(group) }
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

    fun hasChannels(group: Group): Boolean {
        return storage.hasChannels(group)
    }

    fun getChannels(actor: Account, group: Group): List<Channel> {
        if (memberService.findByAccount(group, actor)?.status != MemberStatus.ACTIVE) {
            throw IllegalAccessException("Only active members can access the channels of a group")
        }
        return storage.getChannels(group)
    }

    fun assign(group: Group, reference: Reference) {
        storage.assign(group, reference)
    }

    fun revoke(group: Group, reference: Reference) {
        storage.revoke(group, reference)
    }

    fun getReferences(actor: Account, group: Group): List<Reference> {
        if (memberService.findByAccount(group, actor)?.status != MemberStatus.ACTIVE) {
            throw IllegalAccessException("Only active members can access the references of a group")
        }
        return storage.getReferences(group)
    }

    fun sortReferences(actor: Account, group: Group, referenceIds: List<Long>): List<Reference> {
        val existing = getReferences(actor, group).map { it.id }
        if (referenceIds.sorted() != existing.sorted()) throw InvalidRequestException("References of group ${group.id} do not match")
        storage.sortReferences(group, referenceIds)
        return storage.getReferences(group)
    }

    fun assign(group: Group, permissionSet: PermissionSet) {
        syncMembers(group) { storage.assign(group, permissionSet) }
    }

    fun revoke(group: Group, permissionSet: PermissionSet) {
        syncMembers(group) { storage.revoke(group, permissionSet) }
    }

    private fun <T> syncMembers(group: Group, change: () -> T): T {
        return permissionService.syncAfter(getMembers(group).map { it.accountId }.toSet(), change)
    }

    fun getByPermissionSet(permissionSet: PermissionSet): List<Group> {
        return storage.getByPermissionSet(permissionSet)
    }

    fun getProvidingGroups(permissionSet: PermissionSet): Map<Long, List<Group>> {
        return storage.getByPermissionSet(permissionSet)
            .filter { it.status == GroupStatus.ACTIVE }
            .flatMap { group -> getMembers(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId to group } }
            .groupBy({ it.first }, { it.second })
    }

    fun getPermissionSets(group: Group): List<PermissionSet> {
        return storage.getPermissionSets(listOf(group))
    }

    fun assign(group: Group, site: Site, visibleForAll: Boolean) {
        storage.assign(group, site, visibleForAll)
        notify { it.handleSiteChanged(group) }
    }

    fun revokeSite(group: Group) {
        storage.revokeSite(group)
        notify { it.handleSiteChanged(group) }
    }

    fun getSite(group: Group): GroupSite? {
        return storage.getSite(group)
    }

    fun getBySite(site: Site): List<SiteGroup> {
        return storage.getBySite(site)
    }

    fun getMembers(group: Group): List<Member> {
        return memberService.get(group)
    }

    fun addAnnouncement(actor: Account, group: Group, request: AnnouncementChangeRequest): Announcement {
        val announcement = announcementService.create(actor, request)
        storage.add(group, announcement)
        notify { it.announcementAdded(actor, group, announcement) }
        return announcement
    }

    fun removeAnnouncement(actor: Account, group: Group, announcementId: Long): Announcement? {
        val announcement = announcementService.get(announcementId) ?: return null
        if (!storage.isAssigned(group, announcement)) return null
        storage.remove(group, announcement)
        notify { it.announcementRemoved(actor, group, announcement) }
        return announcementService.delete(actor, announcementId)
    }

    fun getAnnouncements(group: Group, pageable: Pageable): Page<Announcement> {
        return storage.getAnnouncements(group, pageable)
    }

    fun getUpcomingEvents(group: Group, pageable: Pageable): Page<Event> {
        val ownerIds = getMembers(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
        return eventService.getUpcoming(ownerIds, pageable)
    }

    fun getArea(id: Long): Area? {
        return areaService.get(id)
    }

    fun getAreas(pageable: Pageable): Page<Area> {
        return areaService.getAll(pageable)
    }

    fun createArea(actor: Account, request: AreaChangeRequest): Area {
        return areaService.create(actor, request)
    }

    fun updateArea(actor: Account, id: Long, request: AreaChangeRequest): Area {
        return areaService.update(actor, id, request)
    }

    fun deleteArea(actor: Account, id: Long): Area? {
        if (storage.existsByArea(id)) throw InvalidRequestException("Area $id is still used by a group")
        return areaService.delete(actor, id)
    }

    fun getProperty(id: Long): Property? {
        return propertyService.get(id)
    }

    fun getProperties(pageable: Pageable): Page<Property> {
        return propertyService.getAll(pageable)
    }

    fun createProperty(actor: Account, request: PropertyChangeRequest): Property {
        return propertyService.create(actor, request)
    }

    fun updateProperty(actor: Account, id: Long, request: PropertyChangeRequest): Property {
        val existing = propertyService.get(id)
        if (existing != null && existing.type != request.type && storage.existsByProperty(id)) {
            throw InvalidRequestException("Type of property $id cannot be changed cause it is used by a group")
        }
        return propertyService.update(actor, id, request)
    }

    fun deleteProperty(actor: Account, id: Long): Property? {
        return propertyService.delete(actor, id)
    }

    fun getResponsibility(id: Long): Responsibility? {
        return responsibilityService.get(id)
    }

    fun getResponsibilities(pageable: Pageable): Page<Responsibility> {
        return responsibilityService.getAll(pageable)
    }

    fun createResponsibility(actor: Account, request: ResponsibilityChangeRequest): Responsibility {
        return responsibilityService.create(actor, request)
    }

    fun updateResponsibility(actor: Account, id: Long, request: ResponsibilityChangeRequest): Responsibility {
        return responsibilityService.update(actor, id, request)
    }

    fun deleteResponsibility(actor: Account, id: Long): Responsibility? {
        return responsibilityService.delete(actor, id)
    }

    override fun delete(actor: Account, id: Long): Group? {
        val group = storage.get(id) ?: return null
        notify { it.handleDeleting(actor, group) }
        memberService.deleteByGroup(actor, group)
        return super.delete(actor, id)
    }

    override fun isValid(request: GroupChangeRequest) {
        if (request.title.isBlank()) throw InvalidRequestException("Title cannot be blank")
        if (request.maxMembers != null && request.maxMembers < 1) throw InvalidRequestException("Max members must be positive")
        if (areaService.get(request.areaId) == null) throw InvalidRequestException("Cannot find area ${request.areaId}")
        propertyService.validateValues(request.properties)
    }
}
