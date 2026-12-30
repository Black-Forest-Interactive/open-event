package de.sambalmueslie.openevent.core.module.worship.song

import de.sambalmueslie.openevent.core.base.reference.ReferenceCrudService
import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.base.reference.api.ReferenceChangeRequest
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.db.SongReferenceRelation
import de.sambalmueslie.openevent.core.module.worship.song.db.SongReferenceRelationRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class SongReferenceService(
    private val repository: SongReferenceRelationRepository,
    private val service: ReferenceCrudService,
) {

    fun get(songs: List<Song>): Map<Long, List<Reference>> {
        if (songs.isEmpty()) return emptyMap()
        val relations = repository.findBySongIdInOrderByPosition(songs.map { it.id }.toSet())
        val references = service.getByIds(relations.map { it.referenceId }.toSet()).associateBy { it.id }
        return relations.groupBy({ it.songId }, { references[it.referenceId] }).mapValues { it.value.filterNotNull() }
    }

    fun get(song: Song): List<Reference> = get(listOf(song))[song.id].orEmpty()

    fun get(song: Song, id: Long): Reference? = get(song).find { it.id == id }

    @Transactional
    open fun create(actor: Account, song: Song, request: ReferenceChangeRequest): Reference {
        val position = repository.findBySongIdInOrderByPosition(setOf(song.id)).lastOrNull()?.let { it.position + 1 } ?: 0
        return service.create(actor, request).also { repository.save(SongReferenceRelation(song.id, it.id, position)) }
    }

    @Transactional
    open fun sort(song: Song, referenceIds: List<Long>): List<Reference> {
        if (referenceIds.sorted() != get(song).map { it.id }.sorted()) throw InvalidRequestException("References of song ${song.id} do not match")
        referenceIds.forEachIndexed { index, referenceId -> repository.updatePosition(song.id, referenceId, index) }
        return get(song)
    }

    fun deleteAll(actor: Account, song: Song) {
        repository.findBySongIdInOrderByPosition(setOf(song.id)).forEach { service.delete(actor, it.referenceId) }
    }
}
