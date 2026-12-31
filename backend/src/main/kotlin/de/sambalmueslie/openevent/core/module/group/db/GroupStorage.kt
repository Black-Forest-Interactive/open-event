package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.base.channel.api.Channel
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.schedule.api.Schedule
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.GroupProperty
import de.sambalmueslie.openevent.core.module.group.api.GroupReference
import de.sambalmueslie.openevent.core.module.group.api.GroupSite
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.SiteGroup
import de.sambalmueslie.openevent.core.module.site.api.Site
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable

interface GroupStorage : Storage<Long, Group, GroupChangeRequest> {
    fun resetCache()
    fun getByStatus(status: GroupStatus, pageable: Pageable): Page<Group>
    fun getByStatusIn(status: GroupStatus, ids: Set<Long>, pageable: Pageable): Page<Group>
    fun getByStatusNotIn(status: GroupStatus, ids: Set<Long>, pageable: Pageable): Page<Group>
    fun getByArea(areaId: Long): List<Group>
    fun getBySchedule(schedule: Schedule): List<Group>
    fun existsByArea(areaId: Long): Boolean
    fun existsByProperty(propertyId: Long): Boolean
    fun assign(group: Group, schedule: Schedule)
    fun revoke(group: Group, schedule: Schedule)
    fun getSchedules(group: Group): List<Schedule>
    fun assign(group: Group, channel: Channel)
    fun revoke(group: Group, channel: Channel)
    fun hasChannels(group: Group): Boolean
    fun getChannels(group: Group): List<Channel>
    fun assign(group: Group, reference: Reference)
    fun revoke(group: Group, reference: Reference)
    fun getReferences(group: Group): List<GroupReference>
    fun setPublished(group: Group, reference: Reference, published: Boolean)
    fun sortReferences(group: Group, referenceIds: List<Long>)
    fun assign(group: Group, permissionSet: PermissionSet)
    fun revoke(group: Group, permissionSet: PermissionSet)
    fun getByPermissionSet(permissionSet: PermissionSet): List<Group>
    fun getPermissionSets(groups: List<Group>): List<PermissionSet>
    fun assign(group: Group, site: Site, visibleForAll: Boolean)
    fun revokeSite(group: Group)
    fun getSite(group: Group): GroupSite?
    fun getSites(): Map<Long, GroupSite>
    fun getBySite(site: Site): List<SiteGroup>
    fun add(group: Group, announcement: Announcement)
    fun remove(group: Group, announcement: Announcement)
    fun isAssigned(group: Group, announcement: Announcement): Boolean
    fun getAnnouncements(group: Group, pageable: Pageable): Page<Announcement>
    fun setCategories(group: Group, categories: List<Category>)
    fun getCategories(group: Group): List<Category>
    fun setAudiences(group: Group, audiences: List<Audience>)
    fun getAudiences(group: Group): List<Audience>
    fun setProperties(group: Group, values: Map<Long, String>)
    fun getProperties(group: Group): List<GroupProperty>
}
