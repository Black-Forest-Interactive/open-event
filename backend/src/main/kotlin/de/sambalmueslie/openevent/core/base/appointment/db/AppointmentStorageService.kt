package de.sambalmueslie.openevent.core.base.appointment.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.time.LocalDate
import java.time.LocalDateTime
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class AppointmentStorageService(
    private val repository: AppointmentRepository,
    converter: AppointmentConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Appointment, AppointmentChangeRequest, AppointmentData>(repository, converter, cacheService, Appointment::class, logger), AppointmentStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AppointmentStorageService::class.java)
        private const val ACCOUNT_REFERENCE = "account"
    }

    override fun create(request: AppointmentChangeRequest, account: Account): Appointment {
        return create(request, mapOf(ACCOUNT_REFERENCE to account))
    }

    override fun createData(request: AppointmentChangeRequest, properties: Map<String, Any>): AppointmentData {
        val account = properties[ACCOUNT_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        return AppointmentData.create(account, request, timeProvider.now())
    }

    override fun updateData(data: AppointmentData, request: AppointmentChangeRequest): AppointmentData {
        return data.update(request, timeProvider.now())
    }

    override fun getUpcoming(ids: Set<Long>, from: LocalDateTime): List<Appointment> {
        if (ids.isEmpty()) return emptyList()
        return repository.findByIdInAndFinishGreaterThanOrderByStart(ids, from).map { it.convert() }
    }

    override fun getStarting(from: LocalDateTime, to: LocalDateTime): List<Appointment> {
        return repository.findByStatusAndStartBetween(AppointmentStatus.ACTIVE, from, to).map { it.convert() }
    }

    override fun getAskAgain(from: LocalDate, to: LocalDate): List<Appointment> {
        return repository.findByStatusAndAskAgainAndRespondUntilBetween(AppointmentStatus.ACTIVE, true, from, to).map { it.convert() }
    }

    override fun updateStatus(id: Long, status: AppointmentStatus): Appointment {
        return patchData(id) { it.update(status, timeProvider.now()) } ?: throw InvalidRequestException("Cannot find appointment $id")
    }
}
