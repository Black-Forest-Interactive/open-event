package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDayPlanRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsDayData
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsDayRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
open class KidsDayService(
    private val repository: KidsDayRepository,
    private val serviceService: KidsServiceService,
    private val referenceService: KidsDayReferenceService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_LENGTH = 255
        private const val MAX_NOTE_LENGTH = 2000
        private const val MAX_DAYS = 53
        private const val MAX_SERVICES = 5
    }

    fun get(kidsGroup: KidsGroup, id: Long): KidsDay? {
        return repository.findByIdAndGroupId(id, kidsGroup.groupId)?.convert()
    }

    fun getFrom(kidsGroup: KidsGroup, from: LocalDate?): List<KidsDay> {
        return repository.findByGroupIdAndDateGreaterThanEqualsOrderByDate(kidsGroup.groupId, from ?: timeProvider.localNow().toLocalDate()).map { it.convert() }
    }

    fun getUpcoming(days: Long): List<KidsDay> {
        val today = timeProvider.localNow().toLocalDate()
        return getBetween(today, today.plusDays(days))
    }

    fun getBetween(from: LocalDate, until: LocalDate): List<KidsDay> {
        return repository.findByDateBetweenOrderByDate(from, until).map { it.convert() }
    }

    @Transactional
    open fun plan(actor: Account, group: Group, kidsGroup: KidsGroup, request: KidsDayPlanRequest): List<KidsDay> {
        if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group ${group.id} is not active")
        validate(request)
        val existing = getFrom(kidsGroup, request.from).map { it.date }.toSet()
        val dates = getDates(request) - existing
        if (dates.isEmpty()) throw InvalidRequestException("All days are already planned")
        return dates.map { date ->
            val day = repository.save(KidsDayData(0, group.id, date, "", "", "", false)).convert()
            request.services.forEach { serviceService.create(actor, group, day, it) }
            day
        }
    }

    fun update(day: KidsDay, request: KidsDayChangeRequest): KidsDay {
        if (request.theme.length > MAX_LENGTH) throw InvalidRequestException("Theme is too long")
        if (request.program.length > MAX_LENGTH) throw InvalidRequestException("Program is too long")
        if (request.note.length > MAX_NOTE_LENGTH) throw InvalidRequestException("Note is too long")
        return save(day.copy(theme = request.theme, program = request.program, note = request.note))
    }

    @Transactional
    open fun setCanceled(actor: Account, group: Group, day: KidsDay, canceled: Boolean): KidsDay {
        if (day.canceled == canceled) return day
        if (canceled) serviceService.cancelAll(actor, day) else serviceService.reactivateAll(actor, group, day)
        return save(day.copy(canceled = canceled))
    }

    @Transactional
    open fun delete(actor: Account, day: KidsDay): KidsDay {
        serviceService.deleteAll(actor, day)
        referenceService.deleteAll(actor, setOf(day.id))
        repository.deleteById(day.id)
        return day
    }

    fun deleteReferences(actor: Account, group: Group) {
        referenceService.deleteAll(actor, repository.findByGroupId(group.id).map { it.id }.toSet())
    }

    private fun save(day: KidsDay): KidsDay {
        return repository.update(KidsDayData(day.id, day.groupId, day.date, day.theme, day.program, day.note, day.canceled)).convert()
    }

    private fun getDates(request: KidsDayPlanRequest): List<LocalDate> {
        return generateSequence(request.from) { it.plusWeeks(1) }.takeWhile { !it.isAfter(request.until) }.take(MAX_DAYS + 1).toList()
    }

    private fun validate(request: KidsDayPlanRequest) {
        if (request.until.isBefore(request.from)) throw InvalidRequestException("End must not be before the start")
        if (getDates(request).size > MAX_DAYS) throw InvalidRequestException("Only one year can be planned at once")
        if (request.services.isEmpty() || request.services.size > MAX_SERVICES) throw InvalidRequestException("Between 1 and $MAX_SERVICES services are needed")
        if (request.services.map { it.start }.toSet().size != request.services.size) throw InvalidRequestException("Services must start at different times")
    }
}
