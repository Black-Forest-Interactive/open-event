package de.sambalmueslie.openevent.gateway.external.appointment

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswerRequest
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentLink
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentLinkService
import de.sambalmueslie.openevent.core.module.group.appointment.GroupAppointmentRoomService
import de.sambalmueslie.openevent.core.module.group.assignment.GroupAssignmentService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.worship.WorshipModule
import de.sambalmueslie.openevent.core.module.worship.service.WorshipPlanService
import de.sambalmueslie.openevent.core.module.worship.service.WorshipService
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipStatus
import de.sambalmueslie.openevent.core.module.worship.song.SongReferenceService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import jakarta.inject.Singleton

@Singleton
class ExternalAppointmentService(
    private val linkService: GroupAppointmentLinkService,
    private val appointmentService: AppointmentCrudService,
    private val roomService: GroupAppointmentRoomService,
    private val assignmentService: GroupAssignmentService,
    private val accountService: AccountCrudService,
    private val worshipService: WorshipService,
    private val planService: WorshipPlanService,
    private val referenceService: SongReferenceService,
    private val moduleService: ModuleService,
    audit: AuditService,
) {

    private val logger = audit.getLogger("EXTERNAL Appointment API")

    fun get(token: String): PublicAppointment? = linkService.get(token)?.let { getInfo(it) }

    fun answer(token: String, answer: AppointmentAnswer): PublicAppointment? {
        val link = linkService.get(token) ?: return null
        val invitation = appointmentService.answer(link.account, link.invitation.appointmentId, AppointmentAnswerRequest(answer, null)) ?: return null
        val actor = accountService.getInfo(link.account)
        logger.trace(actor.email.ifBlank { actor.name }, AuditAction.GROUP_APPOINTMENT_ANSWERED, invitation.appointmentId.toString(), invitation)
        return get(token)
    }

    private fun getInfo(link: GroupAppointmentLink): PublicAppointment {
        val appointment = link.appointment.appointment
        return PublicAppointment(
            appointment.title,
            appointment.message,
            appointment.start,
            appointment.finish,
            roomService.getPlace(link.appointment),
            link.group.title,
            appointment.status,
            appointment.respondUntil,
            appointment.maybeAllowed,
            link.invitation.answer,
            assignmentService.getNames(link.appointment)[link.account.id].orEmpty(),
            appointmentService.isOpen(appointment),
            link.appointment.serviceId?.let { getProgram(it) },
        )
    }

    private fun getProgram(serviceId: Long): PublicProgram? {
        if (!moduleService.isEnabled(WorshipModule.KEY) || !moduleService.isEnabled(SiteModule.KEY)) return null
        val worship = worshipService.get(serviceId)?.takeIf { it.status == WorshipStatus.ACTIVE } ?: return null
        val plan = planService.getPlan(worship)
        if (plan.entries.isEmpty()) return null
        val references = referenceService.get(plan.entries.mapNotNull { it.song }.distinctBy { it.id })
        val items = plan.entries.map { PublicProgramItem.create(it, references[it.song?.id].orEmpty()) }
        return PublicProgram(worship.title, worship.theme, worship.start, plan.finish, plan.minutes, items)
    }
}
