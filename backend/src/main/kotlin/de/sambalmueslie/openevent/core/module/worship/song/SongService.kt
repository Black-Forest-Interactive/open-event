package de.sambalmueslie.openevent.core.module.worship.song

import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.api.SongChangeRequest
import de.sambalmueslie.openevent.core.module.worship.song.db.SongData
import de.sambalmueslie.openevent.core.module.worship.song.db.SongRepository
import de.sambalmueslie.openevent.core.module.worship.song.db.SongTagRelation
import de.sambalmueslie.openevent.core.module.worship.song.db.SongTagRelationRepository
import de.sambalmueslie.openevent.core.module.worship.song.program.ProgramService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class SongService(
    private val repository: SongRepository,
    private val tagRepository: SongTagRelationRepository,
    private val referenceService: SongReferenceService,
    private val programService: ProgramService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_LENGTH = 255
        private const val MAX_TEMPO = 400
        private const val MAX_DURATION = 99
        private const val MAX_TAGS = 20
        private val ORDER = compareBy<Song> { it.title.lowercase() }.thenBy { it.author.lowercase() }.thenBy { it.id }
    }

    fun get(id: Long): Song? {
        return repository.findById(id)?.let { convert(listOf(it)).first() }
    }

    fun getAll(sites: List<Site>): List<Song> {
        if (sites.isEmpty()) return emptyList()
        return convert(repository.findBySiteIdIn(sites.map { it.id }.toSet())).sortedWith(ORDER)
    }

    fun getByIds(ids: Set<Long>): List<Song> {
        if (ids.isEmpty()) return emptyList()
        return convert(repository.findByIdIn(ids))
    }

    fun hasSongs(site: Site): Boolean {
        return repository.existsBySiteId(site.id)
    }

    @Transactional
    open fun create(site: Site, request: SongChangeRequest): Song {
        val value = normalize(request)
        val data = SongData(0, site.id, value.title, value.author, value.key, value.meter, value.tempo, value.duration, timeProvider.now())
        return saveTags(repository.save(data), value.tags)
    }

    @Transactional
    open fun update(song: Song, request: SongChangeRequest): Song {
        val value = normalize(request)
        val existing = repository.findById(song.id) ?: throw InvalidRequestException("Cannot find song ${song.id}")
        val data = existing.copy(title = value.title, author = value.author, songKey = value.key, meter = value.meter, tempo = value.tempo, duration = value.duration, updated = timeProvider.now())
        tagRepository.deleteBySongId(song.id)
        return saveTags(repository.update(data), value.tags)
    }

    @Transactional
    open fun delete(actor: Account, song: Song): Song {
        if (programService.isUsed(song)) throw InvalidRequestException("Song ${song.id} is part of a program")
        referenceService.deleteAll(actor, song)
        repository.deleteById(song.id)
        return song
    }

    private fun saveTags(data: SongData, tags: List<String>): Song {
        tags.forEach { tagRepository.save(SongTagRelation(data.id, it)) }
        return data.convert(tags)
    }

    private fun convert(data: List<SongData>): List<Song> {
        if (data.isEmpty()) return emptyList()
        val tags = tagRepository.findBySongIdIn(data.map { it.id }.toSet()).groupBy({ it.songId }, { it.name })
        return data.map { song -> song.convert(tags[song.id].orEmpty().sortedBy { it.lowercase() }) }
    }

    private fun normalize(request: SongChangeRequest): SongChangeRequest {
        val tags = request.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
        return SongChangeRequest(request.title.trim(), request.author.trim(), trim(request.key), trim(request.meter), request.tempo, request.duration, tags).also { validate(it) }
    }

    private fun trim(value: String?) = value?.trim()?.ifEmpty { null }

    private fun validate(request: SongChangeRequest) {
        if (request.title.isEmpty()) throw InvalidRequestException("Title cannot be blank")
        if (request.author.isEmpty()) throw InvalidRequestException("Author cannot be blank")
        val texts = listOfNotNull(request.title, request.author, request.key, request.meter) + request.tags
        if (texts.any { it.length > MAX_LENGTH }) throw InvalidRequestException("Text is too long")
        if (request.tempo != null && request.tempo !in 1..MAX_TEMPO) throw InvalidRequestException("Tempo must be between 1 and $MAX_TEMPO")
        if (request.duration != null && request.duration !in 1..MAX_DURATION) throw InvalidRequestException("Duration must be between 1 and $MAX_DURATION")
        if (request.tags.size > MAX_TAGS) throw InvalidRequestException("Too many tags")
    }
}
