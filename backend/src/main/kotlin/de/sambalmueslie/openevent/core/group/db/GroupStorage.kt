package de.sambalmueslie.openevent.core.group.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.announcement.api.Announcement
import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.category.api.Category
import de.sambalmueslie.openevent.core.channel.api.Channel
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.group.api.GroupProperty
import de.sambalmueslie.openevent.core.group.api.GroupStatus
import de.sambalmueslie.openevent.core.reference.api.Reference
import de.sambalmueslie.openevent.core.schedule.api.Schedule
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable

interface GroupStorage : Storage<Long, Group, GroupChangeRequest> {
    fun getByStatus(status: GroupStatus, pageable: Pageable): Page<Group>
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
    fun getReferences(group: Group): List<Reference>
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
