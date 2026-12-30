package de.sambalmueslie.openevent.core.module.worship.song.program

import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItem
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItemChangeRequest
import de.sambalmueslie.openevent.core.module.worship.song.program.db.ProgramItemData
import de.sambalmueslie.openevent.core.module.worship.song.program.db.ProgramItemRepository
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
open class ProgramService(
    private val repository: ProgramItemRepository,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_LENGTH = 255
        private const val MAX_ITEMS = 100
        private const val MAX_MINUTES = 600
    }

    fun get(serviceId: Long): List<ProgramItem> {
        val (preparation, program) = repository.findByServiceIdOrderByPosition(serviceId).map { it.convert() }.partition { it.start != null }
        return preparation.sortedBy { it.start } + program
    }

    fun count(serviceIds: Set<Long>): Map<Long, Int> {
        if (serviceIds.isEmpty()) return emptyMap()
        return repository.findByServiceIdIn(serviceIds).groupingBy { it.serviceId }.eachCount()
    }

    fun countSongs(serviceIds: Set<Long>): Map<Long, Int> {
        if (serviceIds.isEmpty()) return emptyMap()
        return repository.findByServiceIdIn(serviceIds).filter { it.songId != null }.groupingBy { it.serviceId }.eachCount()
    }

    fun isUsed(song: Song): Boolean {
        return repository.existsBySongId(song.id)
    }

    fun getLastSung(songs: List<Song>): Map<Long, LocalDate> {
        if (songs.isEmpty()) return emptyMap()
        return repository.findUsage(songs.map { it.id }.toSet(), timeProvider.localNow()).associate { it.songId to it.lastStart.toLocalDate() }
    }

    fun getUsage(songs: List<Song>, from: LocalDate): Map<Long, Int> {
        if (songs.isEmpty()) return emptyMap()
        return repository.countUsage(songs.map { it.id }.toSet(), from.atStartOfDay(), timeProvider.localNow()).associate { it.songId to it.amount.toInt() }
    }

    @Transactional
    open fun create(serviceId: Long, request: ProgramItemChangeRequest): ProgramItem {
        val value = normalize(request)
        val items = repository.findByServiceIdOrderByPosition(serviceId)
        if (items.size >= MAX_ITEMS) throw InvalidRequestException("Too many items")
        return repository.save(convert(0, serviceId, items.lastOrNull()?.let { it.position + 1 } ?: 0, value)).convert()
    }

    @Transactional
    open fun update(item: ProgramItem, request: ProgramItemChangeRequest): ProgramItem {
        val value = normalize(request)
        val existing = repository.findByIdAndServiceId(item.id, item.serviceId) ?: throw InvalidRequestException("Cannot find item ${item.id}")
        return repository.update(convert(item.id, item.serviceId, existing.position, value)).convert()
    }

    @Transactional
    open fun sort(serviceId: Long, itemIds: List<Long>): List<ProgramItem> {
        if (itemIds.sorted() != get(serviceId).filter { it.start == null }.map { it.id }.sorted()) throw InvalidRequestException("Items of service $serviceId do not match")
        itemIds.forEachIndexed { index, id -> repository.updatePosition(id, index) }
        return get(serviceId)
    }

    fun delete(item: ProgramItem): ProgramItem {
        repository.deleteById(item.id)
        return item
    }

    private fun convert(id: Long, serviceId: Long, position: Int, value: ProgramItemChangeRequest) =
        ProgramItemData(id, serviceId, position, value.songId, value.title, value.key, value.start, value.minutes, value.personId, value.who, value.note, value.technique)

    private fun normalize(request: ProgramItemChangeRequest): ProgramItemChangeRequest {
        val isSong = request.songId != null
        val value = request.copy(
            title = if (isSong) "" else request.title.trim(),
            key = if (isSong) request.key?.trim()?.ifEmpty { null } else null,
            minutes = if (request.start == null) request.minutes else null,
            who = request.who.trim(),
            note = request.note.trim(),
            technique = request.technique.trim(),
        )
        if (isSong && value.start != null) throw InvalidRequestException("Songs belong to the program")
        if (!isSong && value.title.isEmpty()) throw InvalidRequestException("Title cannot be blank")
        if (listOfNotNull(value.title, value.key, value.who, value.note, value.technique).any { it.length > MAX_LENGTH }) throw InvalidRequestException("Text is too long")
        if (value.minutes != null && value.minutes !in 0..MAX_MINUTES) throw InvalidRequestException("Minutes are not valid")
        return value
    }
}
