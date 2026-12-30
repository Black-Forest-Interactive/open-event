package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsDayReferenceRelation
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsDayReferenceRelationRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class KidsDayReferenceService(
    private val repository: KidsDayReferenceRelationRepository,
    private val service: ReferenceCrudService,
) {

    fun get(days: List<KidsDay>): Map<Long, List<Reference>> {
        if (days.isEmpty()) return emptyMap()
        val relations = repository.findByDayIdInOrderByPosition(days.map { it.id }.toSet())
        val references = service.getByIds(relations.map { it.referenceId }.toSet()).associateBy { it.id }
        return relations.groupBy({ it.dayId }, { references[it.referenceId] }).mapValues { it.value.filterNotNull() }
    }

    fun get(day: KidsDay): List<Reference> = get(listOf(day))[day.id].orEmpty()

    fun get(day: KidsDay, id: Long): Reference? = get(day).find { it.id == id }

    @Transactional
    open fun create(actor: Account, day: KidsDay, request: ReferenceChangeRequest): Reference {
        val position = repository.findByDayIdInOrderByPosition(setOf(day.id)).lastOrNull()?.let { it.position + 1 } ?: 0
        return service.create(actor, request).also { repository.save(KidsDayReferenceRelation(day.id, it.id, position)) }
    }

    @Transactional
    open fun sort(day: KidsDay, referenceIds: List<Long>): List<Reference> {
        if (referenceIds.sorted() != get(day).map { it.id }.sorted()) throw InvalidRequestException("References of day ${day.id} do not match")
        referenceIds.forEachIndexed { index, referenceId -> repository.updatePosition(day.id, referenceId, index) }
        return get(day)
    }

    fun deleteAll(actor: Account, dayIds: Set<Long>) {
        if (dayIds.isNotEmpty()) repository.findByDayIdInOrderByPosition(dayIds).forEach { service.delete(actor, it.referenceId) }
    }
}
