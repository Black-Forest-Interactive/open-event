package de.sambalmueslie.openevent.core.module.group.db

import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.announcement.db.AnnouncementStorage
import de.sambalmueslie.openevent.core.module.group.api.Group
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton

@Singleton
class GroupAnnouncementRelationService(
    private val repository: GroupAnnouncementRelationRepository,
    private val storage: AnnouncementStorage,
) {

    fun assign(group: Group, announcement: Announcement) {
        if (isAssigned(group, announcement)) return
        repository.save(GroupAnnouncementRelation(group.id, announcement.id))
    }

    fun revoke(group: Group, announcement: Announcement) {
        repository.deleteByGroupIdAndAnnouncementId(group.id, announcement.id)
    }

    fun isAssigned(group: Group, announcement: Announcement): Boolean {
        return repository.existsByGroupIdAndAnnouncementId(group.id, announcement.id)
    }

    fun get(group: Group, pageable: Pageable): Page<Announcement> {
        val relations = repository.findByGroupIdOrderByAnnouncementIdDesc(group.id, pageable.withoutSort())
        val result = storage.getByIds(relations.content.map { it.announcementId }.toSet()).sortedByDescending { it.id }
        return Page.of(result, relations.pageable, relations.totalSize)
    }

    fun delete(data: GroupData) {
        val announcementIds = repository.findByGroupId(data.id).map { it.announcementId }
        repository.deleteByGroupId(data.id)
        announcementIds.forEach { storage.delete(it) }
    }
}
