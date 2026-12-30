package de.sambalmueslie.openevent.core.base.absence

import de.sambalmueslie.openevent.core.base.absence.api.Absence
import de.sambalmueslie.openevent.core.base.absence.api.AbsenceChangeRequest
import de.sambalmueslie.openevent.core.base.absence.db.AbsenceData
import de.sambalmueslie.openevent.core.base.absence.db.AbsenceRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
class AbsenceService(
    private val repository: AbsenceRepository,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_LENGTH = 255
    }

    fun getUpcoming(account: Account): List<Absence> {
        return repository.findByAccountIdAndFinishGreaterThanEqualsOrderByStart(account.id, getToday()).map { it.convert() }
    }

    fun getBetween(accountIds: Set<Long>, from: LocalDate, until: LocalDate): List<Absence> {
        if (accountIds.isEmpty()) return emptyList()
        return repository.findByAccountIdInAndStartLessThanEqualsAndFinishGreaterThanEquals(accountIds, until, from).map { it.convert() }
    }

    fun create(account: Account, request: AbsenceChangeRequest): Absence {
        validate(request)
        return repository.save(AbsenceData(0, account.id, request.start, request.finish, request.note.trim())).convert()
    }

    fun delete(account: Account, id: Long): Absence? {
        val absence = repository.findByIdAndAccountId(id, account.id)?.convert() ?: return null
        repository.deleteById(id)
        return absence
    }

    private fun validate(request: AbsenceChangeRequest) {
        if (request.finish.isBefore(request.start)) throw InvalidRequestException("End must not be before the start")
        if (request.finish.isBefore(getToday())) throw InvalidRequestException("Absence must not be in the past")
        if (request.note.trim().length > MAX_LENGTH) throw InvalidRequestException("Note is too long")
    }

    private fun getToday() = timeProvider.localNow().toLocalDate()
}
