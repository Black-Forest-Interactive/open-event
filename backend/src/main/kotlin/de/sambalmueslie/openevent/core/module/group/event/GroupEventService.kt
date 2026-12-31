package de.sambalmueslie.openevent.core.module.group.event

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.event.db.GroupEventRelation
import de.sambalmueslie.openevent.core.module.group.event.db.GroupEventRelationRepository
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class GroupEventService(
    private val repository: GroupEventRelationRepository,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val eventService: EventCrudService,
) {

    fun getHost(event: Event): Group? {
        return repository.findByEventId(event.id)?.let { groupService.get(it.groupId) }
    }

    @Transactional
    open fun setHost(event: Event, group: Group?) {
        repository.deleteByEventId(event.id)
        group?.let { repository.save(GroupEventRelation(event.id, it.id)) }
    }

    fun getUpcoming(group: Group, pageable: Pageable): Page<Event> {
        val ownerIds = memberService.get(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
        return eventService.getUpcoming(ownerIds, getHostedIds(group), pageable)
    }

    fun getUpcomingHosted(group: Group, pageable: Pageable): Page<Event> {
        return eventService.getUpcoming(emptySet(), getHostedIds(group), pageable)
    }

    private fun getHostedIds(group: Group) = repository.findByGroupId(group.id).map { it.eventId }.toSet()

}
