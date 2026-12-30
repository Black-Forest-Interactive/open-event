package de.sambalmueslie.openevent.core.module.worship.service

import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.worship.service.api.Worship
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPerson
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPersonChangeRequest
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipData
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipPersonData
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipPersonRepository
import de.sambalmueslie.openevent.core.module.worship.service.db.WorshipRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDate
import java.time.LocalDateTime

@Singleton
open class WorshipService(
    private val repository: WorshipRepository,
    private val personRepository: WorshipPersonRepository,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_LENGTH = 255
        private const val MAX_PEOPLE = 30
    }

    fun get(id: Long): Worship? = repository.findById(id)?.convert()

    fun getByIds(ids: Set<Long>): List<Worship> {
        if (ids.isEmpty()) return emptyList()
        return repository.findByIdIn(ids).map { it.convert() }
    }

    fun getFrom(siteIds: Set<Long>, from: LocalDate): List<Worship> {
        if (siteIds.isEmpty()) return emptyList()
        return repository.findBySiteIdInAndStartGreaterThanEquals(siteIds, from.atStartOfDay()).map { it.convert() }.sortedWith(compareBy({ it.start }, { it.id }))
    }

    fun getUnsent(from: LocalDateTime, to: LocalDateTime): List<Worship> {
        return repository.findByStatusAndSentIsNullAndStartBetween(WorshipStatus.ACTIVE, from, to).map { it.convert() }
    }

    fun getPeople(worship: Worship): List<WorshipPerson> = personRepository.findByServiceIdOrderByPosition(worship.id).map { it.convert() }

    fun getIds(account: Account): Set<Long> = personRepository.findByAccountId(account.id).map { it.serviceId }.toSet()

    fun hasServices(site: Site): Boolean = repository.existsBySiteId(site.id)

    @Transactional
    open fun create(site: Site, request: WorshipChangeRequest): Worship {
        val value = normalize(request)
        val now = timeProvider.now()
        val data = WorshipData(0, site.id, value.title, value.theme, value.special, value.offering, value.start, WorshipStatus.ACTIVE, now, null, now)
        val result = repository.save(data).convert()
        savePeople(result, value.people)
        return result
    }

    @Transactional
    open fun update(worship: Worship, request: WorshipChangeRequest): Worship {
        val value = normalize(request)
        val existing = getActive(worship)
        val data = existing.copy(title = value.title, theme = value.theme, special = value.special, offering = value.offering, start = value.start, changed = timeProvider.now())
        savePeople(worship, value.people)
        return repository.update(data).convert()
    }

    fun cancel(worship: Worship): Worship {
        return repository.update(getActive(worship).copy(status = WorshipStatus.CANCELED, changed = timeProvider.now())).convert()
    }

    fun checkActive(worship: Worship) {
        if (worship.status != WorshipStatus.ACTIVE) throw InvalidRequestException("Service ${worship.id} is canceled")
    }

    fun markChanged(worship: Worship) = repository.markChanged(worship.id, timeProvider.now())

    fun markSent(worship: Worship) = repository.markSent(worship.id, timeProvider.now())

    fun markFirstSent(worship: Worship): Boolean = repository.markFirstSent(worship.id, timeProvider.now()) > 0

    private fun getActive(worship: Worship): WorshipData {
        val data = repository.findById(worship.id) ?: throw InvalidRequestException("Cannot find service ${worship.id}")
        checkActive(data.convert())
        return data
    }

    private fun savePeople(worship: Worship, people: List<WorshipPersonChangeRequest>) {
        val existingIds = getPeople(worship).map { it.id }.toSet()
        val ids = people.mapNotNull { it.id }
        if (ids.size != ids.toSet().size || !existingIds.containsAll(ids)) throw InvalidRequestException("People of service ${worship.id} do not match")
        val removed = existingIds - ids.toSet()
        if (removed.isNotEmpty()) personRepository.deleteByIdIn(removed)
        people.forEachIndexed { index, person ->
            val data = WorshipPersonData(person.id ?: 0, worship.id, index, person.task, person.accountId, person.name)
            if (person.id == null) personRepository.save(data) else personRepository.update(data)
        }
    }

    private fun normalize(request: WorshipChangeRequest): WorshipChangeRequest {
        val people = request.people.map { it.copy(task = it.task.trim(), name = if (it.accountId == null) it.name.trim() else "") }
        val value = request.copy(title = request.title.trim(), theme = request.theme.trim(), special = request.special.trim(), offering = request.offering.trim(), people = people)
        if (value.title.isEmpty()) throw InvalidRequestException("Title cannot be blank")
        if (people.size > MAX_PEOPLE) throw InvalidRequestException("Too many people")
        if (people.any { it.task.isEmpty() }) throw InvalidRequestException("Task cannot be blank")
        val texts = listOf(value.title, value.theme, value.special, value.offering) + people.flatMap { listOf(it.task, it.name) }
        if (texts.any { it.length > MAX_LENGTH }) throw InvalidRequestException("Text is too long")
        return value
    }
}
