package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.appointment.db.GroupAppointmentRelationService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import de.sambalmueslie.openevent.infrastructure.time.localNow
import jakarta.inject.Singleton

@Singleton
class GroupAppointmentService(
    private val relationService: GroupAppointmentRelationService,
    private val appointmentService: AppointmentCrudService,
    private val memberService: MemberCrudService,
    private val roomService: GroupAppointmentRoomService,
    private val timeProvider: TimeProvider,
) {

    fun get(group: Group, id: Long): GroupAppointment? {
        return relationService.get(group, id)
    }

    fun getUpcoming(group: Group): List<GroupAppointment> {
        return relationService.getUpcoming(group.id, timeProvider.localNow())
    }

    fun create(actor: Account, group: Group, request: GroupAppointmentChangeRequest): GroupAppointment {
        if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group ${group.id} is not active")
        appointmentService.validate(request.appointment)
        val accountIds = getAccountIds(group, request)
        val booking = roomService.book(actor, group, request)
        val appointment = appointmentService.create(actor, request.appointment)
        val result = relationService.save(appointment, group, request.allMembers, booking?.id)
        appointmentService.invite(actor, appointment, accountIds)
        return result
    }

    fun update(actor: Account, group: Group, existing: GroupAppointment, request: GroupAppointmentChangeRequest): GroupAppointment {
        val current = appointmentService.getChangeable(existing.appointment.id)
        appointmentService.validate(request.appointment, current)
        val accountIds = getAccountIds(group, request)
        val booking = roomService.book(actor, group, request, existing)
        appointmentService.revoke(current, appointmentService.getInvitations(current).map { it.accountId }.toSet() - accountIds)
        val relation = relationService.save(current, group, request.allMembers, booking?.id)
        val appointment = appointmentService.update(actor, current.id, request.appointment)
        appointmentService.invite(actor, appointment, accountIds)
        return relation.copy(appointment = appointment)
    }

    fun cancel(actor: Account, existing: GroupAppointment): GroupAppointment {
        val appointment = appointmentService.cancel(actor, existing.appointment.id)
        roomService.release(existing)
        return existing.copy(appointment = appointment)
    }

    fun updateMember(actor: Account, member: Member) {
        if (member.status != MemberStatus.ACTIVE) return removeMember(member)
        getOpen(member).filter { it.allMembers }.forEach { appointmentService.invite(actor, it.appointment, setOf(member.accountId)) }
    }

    fun removeMember(member: Member) {
        getOpen(member).forEach { appointmentService.revoke(it.appointment, setOf(member.accountId)) }
    }

    private fun getOpen(member: Member): List<GroupAppointment> {
        return relationService.getUpcoming(member.groupId, timeProvider.localNow()).filter { appointmentService.isOpen(it.appointment) }
    }

    private fun getAccountIds(group: Group, request: GroupAppointmentChangeRequest): Set<Long> {
        val memberIds = memberService.get(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
        if (request.allMembers) return memberIds
        if (request.accountIds.isEmpty()) throw InvalidRequestException("Nobody is invited")
        if (!memberIds.containsAll(request.accountIds)) throw InvalidRequestException("Only active members can be invited")
        return request.accountIds
    }
}
