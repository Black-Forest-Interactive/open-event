package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPersonChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlan
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlanEntry
import de.sambalmueslie.openevent.core.module.worship.song.SongService
import de.sambalmueslie.openevent.core.module.worship.song.program.ProgramService
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItem
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItemChangeRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.Duration

@Singleton
open class WorshipPlanService(
    private val service: WorshipService,
    private val programService: ProgramService,
    private val songService: SongService,
    private val accountService: AccountCrudService,
) {

    fun getPlan(worship: Worship): WorshipPlan {
        val people = service.getPeople(worship)
        val names = people.associate { person -> person.id to (person.accountId?.let { accountService.get(it) }?.let { accountService.getInfo(it).getTitle() } ?: person.name) }
        val tasks = people.associate { it.id to it.task }
        val items = programService.get(worship.id)
        val songs = songService.getByIds(items.mapNotNull { it.songId }.toSet()).associateBy { it.id }
        var minutes = 0
        val entries = items.map { item ->
            val time = item.start ?: worship.start.plusMinutes(minutes.toLong()).toLocalTime()
            minutes += item.minutes ?: 0
            val who = item.who.ifEmpty { names[item.personId].orEmpty() }.ifEmpty { tasks[item.personId].orEmpty() }
            WorshipPlanEntry(item, songs[item.songId], time, who)
        }
        return WorshipPlan(worship, people, names, entries, worship.start.plusMinutes(minutes.toLong()), minutes)
    }

    fun getItem(worship: Worship, itemId: Long): ProgramItem? = programService.get(worship.id).find { it.id == itemId }

    @Transactional
    open fun create(site: Site, request: WorshipChangeRequest, source: Worship?): Worship {
        if (source == null) return service.create(site, request)
        if (source.siteId != site.id) throw InvalidRequestException("Service ${source.id} does not belong to site ${site.id}")
        val complete = source.start.toLocalDate() == request.start.toLocalDate()
        val sourcePeople = service.getPeople(source)
        val people = request.people.ifEmpty {
            sourcePeople.map { if (complete) WorshipPersonChangeRequest(null, it.task, it.accountId, it.name) else WorshipPersonChangeRequest(null, it.task) }
        }
        val result = service.create(site, request.copy(people = people))
        val personIds = service.getPeople(result).associate { it.task.lowercase() to it.id }
        val tasks = sourcePeople.associate { it.id to it.task.lowercase() }
        val shift = Duration.between(source.start.toLocalTime(), request.start.toLocalTime())
        programService.get(source.id).filter { complete || it.songId == null }.forEach { item ->
            val personId = personIds[tasks[item.personId]]
            val copy = ProgramItemChangeRequest(item.songId, item.title, item.key, item.start?.plus(shift), item.minutes, personId, item.who, item.note, item.technique)
            programService.create(result.id, if (complete) copy else copy.copy(who = "", note = ""))
        }
        return result
    }

    @Transactional
    open fun addItem(worship: Worship, request: ProgramItemChangeRequest): ProgramItem = change(worship) {
        programService.create(worship.id, complete(worship, request, null))
    }

    @Transactional
    open fun updateItem(worship: Worship, item: ProgramItem, request: ProgramItemChangeRequest): ProgramItem = change(worship) {
        programService.update(item, complete(worship, request, item))
    }

    @Transactional
    open fun sortItems(worship: Worship, itemIds: List<Long>): List<ProgramItem> = change(worship) { programService.sort(worship.id, itemIds) }

    @Transactional
    open fun removeItem(worship: Worship, item: ProgramItem): ProgramItem = change(worship) { programService.delete(item) }

    private fun <T> change(worship: Worship, action: () -> T): T {
        service.checkActive(worship)
        return action().also { service.markChanged(worship) }
    }

    private fun complete(worship: Worship, request: ProgramItemChangeRequest, existing: ProgramItem?): ProgramItemChangeRequest {
        if (request.personId != null && service.getPeople(worship).none { it.id == request.personId }) throw InvalidRequestException("Cannot find person ${request.personId}")
        val songId = request.songId
        if (songId == null || songId == existing?.songId) return request
        val song = songService.get(songId)?.takeIf { it.siteId == worship.siteId } ?: throw InvalidRequestException("Cannot find song $songId")
        return request.copy(minutes = request.minutes ?: song.duration)
    }
}
