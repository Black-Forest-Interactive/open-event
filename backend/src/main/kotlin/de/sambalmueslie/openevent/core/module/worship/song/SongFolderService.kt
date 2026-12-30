package de.sambalmueslie.openevent.core.module.worship.song

import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.song.db.SongFolderRelation
import de.sambalmueslie.openevent.core.module.worship.song.db.SongFolderRelationRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class SongFolderService(
    private val repository: SongFolderRelationRepository,
    private val service: ReferenceCrudService,
) {

    fun get(site: Site): List<Reference> {
        val relations = repository.findBySiteIdOrderByPosition(site.id)
        val references = service.getByIds(relations.map { it.referenceId }.toSet()).associateBy { it.id }
        return relations.mapNotNull { references[it.referenceId] }
    }

    fun get(site: Site, id: Long): Reference? = get(site).find { it.id == id }

    @Transactional
    open fun create(actor: Account, site: Site, request: ReferenceChangeRequest): Reference {
        val position = repository.findBySiteIdOrderByPosition(site.id).lastOrNull()?.let { it.position + 1 } ?: 0
        return service.create(actor, request).also { repository.save(SongFolderRelation(site.id, it.id, position)) }
    }

    @Transactional
    open fun sort(site: Site, referenceIds: List<Long>): List<Reference> {
        if (referenceIds.sorted() != get(site).map { it.id }.sorted()) throw InvalidRequestException("Folders of site ${site.id} do not match")
        referenceIds.forEachIndexed { index, referenceId -> repository.updatePosition(site.id, referenceId, index) }
        return get(site)
    }

    fun deleteAll(actor: Account, site: Site) {
        repository.findBySiteIdOrderByPosition(site.id).forEach { service.delete(actor, it.referenceId) }
    }
}
