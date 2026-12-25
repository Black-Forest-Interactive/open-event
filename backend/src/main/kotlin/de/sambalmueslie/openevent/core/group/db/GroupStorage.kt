package de.sambalmueslie.openevent.core.group.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.audience.api.Audience
import de.sambalmueslie.openevent.core.category.api.Category
import de.sambalmueslie.openevent.core.channel.api.Channel
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.group.api.GroupChangeRequest
import de.sambalmueslie.openevent.core.group.api.GroupProperty
import de.sambalmueslie.openevent.core.schedule.api.Schedule

interface GroupStorage : Storage<Long, Group, GroupChangeRequest> {
    fun existsByArea(areaId: Long): Boolean
    fun existsByProperty(propertyId: Long): Boolean
    fun assign(group: Group, schedule: Schedule)
    fun revoke(group: Group, schedule: Schedule)
    fun getSchedules(group: Group): List<Schedule>
    fun assign(group: Group, channel: Channel)
    fun revoke(group: Group, channel: Channel)
    fun getChannels(group: Group): List<Channel>
    fun setCategories(group: Group, categories: List<Category>)
    fun getCategories(group: Group): List<Category>
    fun setAudiences(group: Group, audiences: List<Audience>)
    fun getAudiences(group: Group): List<Audience>
    fun setProperties(group: Group, values: Map<Long, String>)
    fun getProperties(group: Group): List<GroupProperty>
}
