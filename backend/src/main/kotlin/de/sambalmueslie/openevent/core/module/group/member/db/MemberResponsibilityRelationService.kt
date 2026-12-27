package de.sambalmueslie.openevent.core.module.group.member.db

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.base.responsibility.db.ResponsibilityStorage
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import jakarta.inject.Singleton

@Singleton
class MemberResponsibilityRelationService(
    private val repository: MemberResponsibilityRelationRepository,
    private val storage: ResponsibilityStorage,
) {

    fun get(members: List<Member>): Map<Long, List<Responsibility>> {
        if (members.isEmpty()) return emptyMap()
        val relations = repository.findByMemberIdIn(members.map { it.id }.toSet())
        val responsibilities = storage.getByIds(relations.map { it.responsibilityId }.toSet()).associateBy { it.id }
        return relations.groupBy({ it.memberId }, { responsibilities[it.responsibilityId] })
            .mapValues { (_, values) -> values.filterNotNull().sortedBy { it.name } }
    }

    fun set(member: Member, responsibilities: List<Responsibility>) {
        val existingIds = repository.findByMemberIdIn(setOf(member.id)).map { it.responsibilityId }.toSet()
        val newIds = responsibilities.map { it.id }.toSet()

        val toAdd = (newIds - existingIds).map { MemberResponsibilityRelation(member.id, it) }
        if (toAdd.isNotEmpty()) repository.saveAll(toAdd)

        (existingIds - newIds).forEach { repository.deleteByMemberIdAndResponsibilityId(member.id, it) }
    }
}
