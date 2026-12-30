package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignment
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsService
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsAssignmentData
import de.sambalmueslie.openevent.core.module.worship.kids.db.KidsAssignmentRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton

@Singleton
class KidsAssignmentService(
    private val repository: KidsAssignmentRepository,
    private val dayService: KidsDayService,
    private val serviceService: KidsServiceService,
    private val appointmentService: AppointmentCrudService,
    private val memberService: MemberCrudService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_LENGTH = 255
        private const val MAX_AMOUNT = 99
    }

    fun get(services: List<KidsService>): Map<Long, List<KidsAssignment>> {
        if (services.isEmpty()) return emptyMap()
        return repository.findByAppointmentIdInOrderById(services.map { it.appointment.id }.toSet()).map { it.convert() }.groupBy { it.appointmentId }
    }

    fun get(service: KidsService): List<KidsAssignment> = get(listOf(service))[service.appointment.id].orEmpty()

    fun create(actor: Account, group: Group, kidsGroup: KidsGroup, service: KidsService, request: KidsAssignmentChangeRequest): KidsAssignment {
        validate(group, kidsGroup, service, request)
        val amount = if (request.accountId == null) request.amount else 1
        val notified = if (request.accountId == actor.id) timeProvider.now() else null
        return repository.save(KidsAssignmentData(0, service.appointment.id, request.responsibilityId, request.accountId, request.name.trim(), amount, notified)).convert()
    }

    fun delete(service: KidsService, id: Long): KidsAssignment? {
        val assignment = get(service).find { it.id == id } ?: return null
        repository.deleteById(id)
        return assignment
    }

    fun removeMember(kidsGroup: KidsGroup, member: Member) {
        val open = serviceService.get(dayService.getFrom(kidsGroup, null)).values.flatten().map { it.appointment }.filter { appointmentService.isOpen(it) }
        if (open.isNotEmpty()) repository.deleteByAppointmentIdInAndAccountId(open.map { it.id }.toSet(), member.accountId)
    }

    private fun validate(group: Group, kidsGroup: KidsGroup, service: KidsService, request: KidsAssignmentChangeRequest) {
        if (service.appointment.status != AppointmentStatus.ACTIVE) throw InvalidRequestException("Service is canceled")
        if (request.responsibilityId != null && request.responsibilityId !in kidsGroup.responsibilityIds) throw InvalidRequestException("Task does not belong to group ${group.id}")
        if ((request.accountId == null) == request.name.isBlank()) throw InvalidRequestException("Either a person or a name is needed")
        if (request.name.trim().length > MAX_LENGTH) throw InvalidRequestException("Name is too long")
        if (request.amount !in 1..MAX_AMOUNT) throw InvalidRequestException("Amount is not valid")
        if (request.accountId == null) return
        if (memberService.get(group).none { it.accountId == request.accountId && it.status == MemberStatus.ACTIVE }) throw InvalidRequestException("Only active members can be assigned")
        if (get(service).any { it.accountId == request.accountId }) throw InvalidRequestException("Person is already assigned")
    }
}
