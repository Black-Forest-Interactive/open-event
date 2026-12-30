package de.sambalmueslie.openevent.core.module.group.assignment

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignment
import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.assignment.db.GroupAssignmentRelation
import de.sambalmueslie.openevent.core.module.group.assignment.db.GroupAssignmentRelationRepository
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.task.GroupTaskService
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class GroupAssignmentService(
    private val repository: GroupAssignmentRelationRepository,
    private val taskService: GroupTaskService,
    private val memberService: MemberCrudService,
    private val appointmentService: AppointmentCrudService,
    private val responsibilityService: ResponsibilityCrudService,
) {

    fun get(appointmentIds: Set<Long>): Map<Long, List<GroupAssignment>> {
        if (appointmentIds.isEmpty()) return emptyMap()
        return repository.findByAppointmentIdIn(appointmentIds).map { it.convert() }.groupBy { it.appointmentId }
    }

    fun getNames(value: GroupAppointment): Map<Long, List<String>> {
        val assignments = get(value)
        if (assignments.isEmpty()) return emptyMap()
        val names = responsibilityService.getByIds(assignments.map { it.responsibilityId }.toSet()).associate { it.id to it.name }
        val positions = taskService.get(value.groupId).map { it.responsibilityId }
        return assignments.sortedBy { positions.indexOf(it.responsibilityId) }.groupBy({ it.accountId }, { names[it.responsibilityId] }).mapValues { it.value.filterNotNull() }
    }

    @Transactional
    open fun set(value: GroupAppointment, requests: List<GroupAssignmentChangeRequest>): Set<Long> {
        val appointment = appointmentService.getChangeable(value.appointment.id)
        if (value.type != GroupAppointmentType.SERVICE) throw InvalidRequestException("Appointment ${appointment.id} is not a service")
        val accountIds = requests.map { it.accountId }.toSet()
        if (accountIds.size != requests.size) throw InvalidRequestException("Every person can only be assigned once")
        if (!appointmentService.getInvitations(appointment).map { it.accountId }.containsAll(accountIds)) throw InvalidRequestException("Only invited persons can be assigned")
        if (!getTaskIds(value).containsAll(requests.flatMap { it.responsibilityIds })) throw InvalidRequestException("Task does not belong to group ${value.groupId}")
        val existing = get(value).groupBy({ it.accountId }, { it.responsibilityId })
        val changed = requests.filter { it.responsibilityIds != existing[it.accountId].orEmpty().toSet() }
        val changedIds = changed.map { it.accountId }.toSet()
        remove(appointment.id, changedIds)
        changed.forEach { request -> request.responsibilityIds.forEach { repository.save(GroupAssignmentRelation(appointment.id, request.accountId, it)) } }
        return changedIds
    }

    fun fill(value: GroupAppointment, members: List<Member>) {
        if (value.type != GroupAppointmentType.SERVICE) return
        val taskIds = getTaskIds(value)
        val invited = appointmentService.getInvitations(value.appointment).map { it.accountId }.toSet()
        val open = invited - get(value).map { it.accountId }.toSet()
        val candidates = members.filter { it.status == MemberStatus.ACTIVE && it.accountId in open }
        val responsibilities = memberService.getResponsibilities(candidates)
        candidates.forEach { member ->
            val matching = responsibilities[member.id].orEmpty().map { it.id }.filter { it in taskIds }
            matching.singleOrNull()?.let { repository.save(GroupAssignmentRelation(value.appointment.id, member.accountId, it)) }
        }
    }

    fun removeObsolete(value: GroupAppointment) {
        val obsolete = get(value).map { it.responsibilityId }.toSet() - getTaskIds(value)
        if (obsolete.isNotEmpty()) repository.deleteByAppointmentIdAndResponsibilityIdIn(value.appointment.id, obsolete)
    }

    fun remove(appointmentId: Long, accountIds: Set<Long>) {
        if (accountIds.isNotEmpty()) repository.deleteByAppointmentIdAndAccountIdIn(appointmentId, accountIds)
    }

    private fun get(value: GroupAppointment) = get(setOf(value.appointment.id))[value.appointment.id].orEmpty()

    private fun getTaskIds(value: GroupAppointment) = taskService.get(value.groupId).map { it.responsibilityId }.toSet()
}
