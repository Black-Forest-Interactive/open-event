package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.appointment.db.GroupAppointmentRelationService
import de.sambalmueslie.openevent.core.module.group.appointment.notification.GroupAppointmentNotificationHandler
import de.sambalmueslie.openevent.core.module.group.assignment.GroupAssignmentService
import de.sambalmueslie.openevent.core.module.group.assignment.api.GroupAssignmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.task.GroupTaskService
import de.sambalmueslie.openevent.core.module.group.task.api.GroupTask
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton

@Singleton
open class GroupAppointmentService(
    private val relationService: GroupAppointmentRelationService,
    private val appointmentService: AppointmentCrudService,
    private val memberService: MemberCrudService,
    private val roomService: GroupAppointmentRoomService,
    private val taskService: GroupTaskService,
    private val assignmentService: GroupAssignmentService,
    private val notificationHandler: GroupAppointmentNotificationHandler,
    private val timeProvider: TimeProvider,
) {

    fun get(group: Group, id: Long): GroupAppointment? {
        return relationService.get(group, id)
    }

    fun getByService(serviceId: Long): List<GroupAppointment> {
        return relationService.getByService(serviceId).filter { it.appointment.status == AppointmentStatus.ACTIVE }
    }

    fun getServiceIds(groupIds: Set<Long>): Set<Long> {
        return relationService.getWithService(groupIds).filter { it.appointment.status == AppointmentStatus.ACTIVE }.mapNotNull { it.serviceId }.toSet()
    }

    fun getUpcoming(group: Group): List<GroupAppointment> {
        return relationService.getUpcoming(group.id, timeProvider.localNow())
    }

    fun create(actor: Account, group: Group, request: GroupAppointmentChangeRequest): GroupAppointment {
        if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group ${group.id} is not active")
        checkType(group, request)
        appointmentService.validate(request.appointment)
        val accountIds = getAccountIds(group, request)
        val booking = roomService.book(actor, group, request)
        val appointment = appointmentService.create(actor, request.appointment)
        val result = relationService.save(appointment, group, request.type, request.allMembers, booking?.id, getServiceId(request))
        invite(actor, result, accountIds, memberService.get(group))
        notificationHandler.handleCreated(actor, result)
        return result
    }

    fun update(actor: Account, group: Group, existing: GroupAppointment, request: GroupAppointmentChangeRequest): GroupAppointment {
        val current = appointmentService.getChangeable(existing.appointment.id)
        checkType(group, request)
        appointmentService.validate(request.appointment, current)
        val accountIds = getAccountIds(group, request)
        val booking = roomService.book(actor, group, request, existing)
        val invited = appointmentService.getInvitations(current).map { it.accountId }.toSet()
        revoke(current, invited - accountIds)
        val relation = relationService.save(current, group, request.type, request.allMembers, booking?.id, getServiceId(request))
        val appointment = appointmentService.update(actor, current.id, request.appointment)
        val added = if (existing.type == relation.type) accountIds - invited else accountIds
        val result = relation.copy(appointment = appointment)
        invite(actor, result, accountIds, memberService.get(group).filter { it.accountId in added })
        return result
    }

    private fun invite(actor: Account, value: GroupAppointment, accountIds: Set<Long>, members: List<Member>) {
        val added = appointmentService.addInvitations(value.appointment, accountIds)
        assignmentService.fill(value, members)
        appointmentService.notifyInvited(actor, value.appointment, added)
    }

    fun assign(actor: Account, value: GroupAppointment, requests: List<GroupAssignmentChangeRequest>) {
        val changed = assignmentService.set(value, requests)
        notificationHandler.handleAssigned(actor, value, changed)
    }

    fun cancel(actor: Account, existing: GroupAppointment): GroupAppointment {
        val appointment = appointmentService.cancel(actor, existing.appointment.id)
        roomService.release(existing)
        return existing.copy(appointment = appointment)
    }

    @Transactional
    open fun setTasks(group: Group, tasks: List<GroupTask>): List<GroupTask> {
        if (group.type != GroupType.TEAM) throw InvalidRequestException("Group ${group.id} is not a team")
        val result = taskService.set(group, tasks)
        val members = memberService.get(group)
        getOpen(group.id).forEach {
            assignmentService.removeObsolete(it)
            assignmentService.fill(it, members)
        }
        return result
    }

    fun updateMember(actor: Account, member: Member) {
        if (member.status != MemberStatus.ACTIVE) return removeMember(member)
        getOpen(member.groupId).forEach {
            invite(actor, it, if (it.allMembers) setOf(member.accountId) else emptySet(), listOf(member))
        }
    }

    fun removeMember(member: Member) {
        getOpen(member.groupId).forEach { revoke(it.appointment, setOf(member.accountId)) }
    }

    private fun revoke(appointment: Appointment, accountIds: Set<Long>) {
        appointmentService.revoke(appointment, accountIds)
        assignmentService.remove(appointment.id, accountIds)
    }

    private fun getServiceId(request: GroupAppointmentChangeRequest) = request.serviceId?.takeIf { request.type == GroupAppointmentType.SERVICE }

    private fun checkType(group: Group, request: GroupAppointmentChangeRequest) {
        if (request.type != GroupAppointmentType.GENERAL && group.type != GroupType.TEAM) throw InvalidRequestException("Only teams have services and rehearsals")
    }

    private fun getOpen(groupId: Long): List<GroupAppointment> {
        return relationService.getUpcoming(groupId, timeProvider.localNow()).filter { appointmentService.isOpen(it.appointment) }
    }

    private fun getAccountIds(group: Group, request: GroupAppointmentChangeRequest): Set<Long> {
        val memberIds = memberService.get(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
        if (request.allMembers) return memberIds
        if (request.accountIds.isEmpty()) throw InvalidRequestException("Nobody is invited")
        if (!memberIds.containsAll(request.accountIds)) throw InvalidRequestException("Only active members can be invited")
        return request.accountIds
    }
}
