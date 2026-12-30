package de.sambalmueslie.openevent.core.module.worship.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsPollRequest
import de.sambalmueslie.openevent.core.module.worship.kids.notification.KidsPollNotificationHandler
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton
import jakarta.transaction.Transactional
import java.time.LocalDate

@Singleton
open class KidsPollService(
    private val dayService: KidsDayService,
    private val serviceService: KidsServiceService,
    private val appointmentService: AppointmentCrudService,
    private val memberService: MemberCrudService,
    private val absenceService: KidsAbsenceService,
    private val notificationHandler: KidsPollNotificationHandler,
) {

    fun start(actor: Account, group: Group, kidsGroup: KidsGroup, request: KidsPollRequest) {
        checkActive(group)
        if (request.until.isBefore(request.from)) throw InvalidRequestException("End must not be before the start")
        val appointments = getOpen(kidsGroup, request.from).filter { !it.start.toLocalDate().isAfter(request.until) }
        if (appointments.isEmpty()) throw InvalidRequestException("There are no services in this period")
        val accountIds = memberService.get(group).filter { it.status == MemberStatus.ACTIVE }.map { it.accountId }.toSet()
        if (accountIds.isEmpty()) throw InvalidRequestException("Group ${group.id} has no active members")
        val added = invite(actor, appointments, accountIds, request.respondUntil).filter { it.second.isNotEmpty() }
        val absent = absenceService.get(added.map { it.first }, accountIds)
        notificationHandler.handleStarted(actor, group, kidsGroup, added.map { it.first }, added.flatMap { (appointment, ids) -> ids - absent[appointment.id].orEmpty() }.toSet())
    }

    fun ask(actor: Account, group: Group, kidsGroup: KidsGroup) {
        checkActive(group)
        val open = getOpen(kidsGroup, null)
        val invited = appointmentService.getInvitations(open).values.flatten().map { it.accountId }.toSet()
        val absent = absenceService.get(open, invited)
        val asked = open.map { it to appointmentService.markAsked(actor, it, absent[it.id].orEmpty()) }.filter { it.second.isNotEmpty() }
        notificationHandler.handleAsked(actor, group, kidsGroup, asked.map { it.first }, asked.flatMap { it.second }.toSet())
    }

    @Transactional
    open fun invite(actor: Account, appointments: List<Appointment>, accountIds: Set<Long>, respondUntil: LocalDate): List<Pair<Appointment, Set<Long>>> {
        return appointments.map { appointment ->
            val current = if (appointment.respondUntil == respondUntil) appointment else appointmentService.update(actor, appointment.id, toRequest(appointment, respondUntil))
            current to appointmentService.addInvitations(current, accountIds)
        }
    }

    private fun getOpen(kidsGroup: KidsGroup, from: LocalDate?): List<Appointment> {
        return serviceService.get(dayService.getFrom(kidsGroup, from)).values.flatten().map { it.appointment }.filter { appointmentService.isOpen(it) }
    }

    private fun checkActive(group: Group) {
        if (group.status != GroupStatus.ACTIVE) throw InvalidRequestException("Group ${group.id} is not active")
    }

    private fun toRequest(appointment: Appointment, respondUntil: LocalDate) = AppointmentChangeRequest(
        appointment.title,
        appointment.message,
        appointment.start,
        appointment.finish,
        appointment.location,
        appointment.needed,
        respondUntil,
        appointment.maybeAllowed,
        appointment.askAgain,
        appointment.reminder
    )
}
