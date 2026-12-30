package de.sambalmueslie.openevent.gateway.external.kids

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsAbsenceService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsAssignmentService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsDayService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsLink
import de.sambalmueslie.openevent.core.module.worship.kids.KidsLinkService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsServiceService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import jakarta.inject.Singleton

@Singleton
class ExternalKidsService(
    private val linkService: KidsLinkService,
    private val dayService: KidsDayService,
    private val serviceService: KidsServiceService,
    private val assignmentService: KidsAssignmentService,
    private val absenceService: KidsAbsenceService,
    private val appointmentService: AppointmentCrudService,
    private val responsibilityService: ResponsibilityCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    private val logger = audit.getLogger("EXTERNAL Kids API")

    fun get(token: String): PublicKidsPoll? = linkService.get(token)?.let { getInfo(it) }

    fun answer(token: String, appointmentId: Long, answer: AppointmentAnswer): PublicKidsPoll? {
        val link = linkService.get(token) ?: return null
        if (getInfo(link).services.none { it.appointmentId == appointmentId }) return null
        val invitation = appointmentService.answer(link.account, appointmentId, AppointmentAnswerRequest(answer, null)) ?: return null
        val actor = accountService.getInfo(link.account)
        logger.trace(actor.email.ifBlank { actor.name }, AuditAction.GROUP_APPOINTMENT_ANSWERED, appointmentId.toString(), invitation)
        return getInfo(link)
    }

    private fun getInfo(link: KidsLink): PublicKidsPoll {
        val accountId = link.account.id
        val days = dayService.getFrom(link.kidsGroup, null).associateBy { it.id }
        val services = serviceService.get(days.values.toList()).values.flatten().filter { it.appointment.status == AppointmentStatus.ACTIVE }.sortedBy { it.appointment.start }
        val appointments = services.map { it.appointment }
        val invitations = appointmentService.getInvitations(appointments)
        val assignments = assignmentService.get(services).mapValues { (_, value) -> value.find { it.accountId == accountId } }
        val tasks = responsibilityService.getByIds(assignments.values.mapNotNull { it?.responsibilityId }.toSet()).associate { it.id to it.name }
        val absences = absenceService.get(appointments, setOf(accountId))
        val infos = services.mapNotNull { service ->
            val appointment = service.appointment
            val answers = invitations[appointment.id].orEmpty()
            val own = answers.find { it.accountId == accountId }
            val assignment = assignments[appointment.id]
            if (own == null && assignment == null) return@mapNotNull null
            PublicKidsPollService(
                appointment.id,
                service.dayId,
                days[service.dayId]?.theme.orEmpty(),
                appointment.start,
                appointment.finish,
                appointment.needed,
                answers.count { it.answer == AppointmentAnswer.YES },
                appointment.respondUntil,
                own?.answer,
                accountId in absences[appointment.id].orEmpty(),
                assignment != null,
                tasks[assignment?.responsibilityId],
                own != null && appointmentService.isOpen(appointment),
            )
        }
        return PublicKidsPoll(link.group.title, infos)
    }
}
