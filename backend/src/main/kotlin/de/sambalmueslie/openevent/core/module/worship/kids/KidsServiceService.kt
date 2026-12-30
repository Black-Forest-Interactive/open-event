package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.appointment.db.GroupAppointmentRelationService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsServiceChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsAppointmentRelation
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsAppointmentRelationRepository
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsAssignmentRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
open class KidsServiceService(
    private val repository: KidsAppointmentRelationRepository,
    private val assignmentRepository: KidsAssignmentRepository,
    private val appointmentService: AppointmentCrudService,
    private val groupRelationService: GroupAppointmentRelationService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_CHILDREN = 999
    }

    fun get(days: List<KidsDay>): Map<Long, List<KidsService>> {
        if (days.isEmpty()) return emptyMap()
        val relations = repository.findByDayIdIn(days.map { it.id }.toSet())
        val appointments = appointmentService.getByIds(relations.map { it.appointmentId }.toSet()).associateBy { it.id }
        return relations.mapNotNull { relation -> appointments[relation.appointmentId]?.let { KidsService(it, relation.dayId, relation.children) } }
            .sortedBy { it.appointment.start }.groupBy { it.dayId }
    }

    fun get(day: KidsDay): List<KidsService> = get(listOf(day))[day.id].orEmpty()

    fun get(day: KidsDay, appointmentId: Long): KidsService? = get(day).find { it.appointment.id == appointmentId }

    fun getAppointmentIds(ids: Set<Long>): Set<Long> {
        if (ids.isEmpty()) return emptySet()
        return repository.findByAppointmentIdIn(ids).map { it.appointmentId }.toSet()
    }

    fun add(actor: Account, group: Group, day: KidsDay, request: KidsServiceChangeRequest): KidsService {
        if (day.canceled) throw InvalidRequestException("Day ${day.id} is canceled")
        checkStart(day, request)
        return create(actor, group, day, request)
    }

    @Transactional
    open fun create(actor: Account, group: Group, day: KidsDay, request: KidsServiceChangeRequest): KidsService {
        val appointment = appointmentService.create(actor, toRequest(group, day, request))
        groupRelationService.save(appointment, group, GroupAppointmentType.GENERAL, false, null)
        repository.save(KidsAppointmentRelation(appointment.id, day.id, null))
        return KidsService(appointment, day.id, null)
    }

    fun update(actor: Account, group: Group, day: KidsDay, service: KidsService, request: KidsServiceChangeRequest): KidsService {
        checkStart(day, request, service)
        return service.copy(appointment = appointmentService.update(actor, service.appointment.id, toRequest(group, day, request, service.appointment.respondUntil)))
    }

    fun cancel(actor: Account, service: KidsService): KidsService {
        return service.copy(appointment = appointmentService.cancel(actor, service.appointment.id))
    }

    fun setChildren(service: KidsService, children: Int?): KidsService {
        if (service.appointment.status != AppointmentStatus.ACTIVE) throw InvalidRequestException("Service is canceled")
        if (service.appointment.start.isAfter(timeProvider.localNow())) throw InvalidRequestException("Service has not started yet")
        if (children != null && children !in 0..MAX_CHILDREN) throw InvalidRequestException("Number of children is not valid")
        repository.update(KidsAppointmentRelation(service.appointment.id, service.dayId, children))
        return service.copy(children = children)
    }

    fun cancelAll(actor: Account, day: KidsDay) {
        get(day).filter { appointmentService.isOpen(it.appointment) }.forEach { cancel(actor, it) }
    }

    fun reactivateAll(actor: Account, group: Group, day: KidsDay) {
        get(day).map { it.appointment }.filter { it.status == AppointmentStatus.CANCELED }.forEach {
            create(actor, group, day, KidsServiceChangeRequest(it.start.toLocalTime(), it.finish.toLocalTime(), it.needed))
            appointmentService.delete(actor, it.id)
        }
    }

    fun deleteAll(actor: Account, day: KidsDay) {
        val appointments = get(day).map { it.appointment }
        if (appointmentService.getInvitations(appointments).isNotEmpty()) throw InvalidRequestException("Day ${day.id} can only be canceled, because people have been asked")
        if (appointments.isNotEmpty() && assignmentRepository.findByAppointmentIdInOrderById(appointments.map { it.id }.toSet()).isNotEmpty()) {
            throw InvalidRequestException("Day ${day.id} can only be canceled, because people are assigned")
        }
        appointments.forEach { appointmentService.delete(actor, it.id) }
    }

    private fun checkStart(day: KidsDay, request: KidsServiceChangeRequest, existing: KidsService? = null) {
        val others = get(day).filter { it.appointment.id != existing?.appointment?.id && it.appointment.status == AppointmentStatus.ACTIVE }
        if (others.any { it.appointment.start.toLocalTime() == request.start }) throw InvalidRequestException("Services must start at different times")
    }

    private fun toRequest(group: Group, day: KidsDay, request: KidsServiceChangeRequest, respondUntil: LocalDate? = null) = AppointmentChangeRequest(
        group.title, "", day.date.atTime(request.start), day.date.atTime(request.finish), "", request.needed, respondUntil, true, false, AppointmentReminder.NONE
    )
}
