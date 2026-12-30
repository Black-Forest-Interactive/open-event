package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.base.appointment.AppointmentCrudService
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.db.GroupAppointmentRelationService
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton

@Singleton
class GroupAppointmentLinkService(
    private val appointmentService: AppointmentCrudService,
    private val relationService: GroupAppointmentRelationService,
    private val groupService: GroupCrudService,
    private val memberService: MemberCrudService,
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
) {

    fun getLinks(appointment: GroupAppointment): Map<Long, String> {
        val url = settingsService.getShareUrl().ifBlank { return emptyMap() }
        return appointmentService.getTokens(appointment.appointment).mapValues { UriBuilder.of(url).path("appointment").path(it.value).toString() }
    }

    fun get(token: String): GroupAppointmentLink? {
        val invitation = appointmentService.getInvitation(token) ?: return null
        val appointment = appointmentService.get(invitation.appointmentId)?.let { relationService.get(it) } ?: return null
        val group = groupService.get(appointment.groupId)?.takeIf { it.status == GroupStatus.ACTIVE } ?: return null
        val account = accountService.get(invitation.accountId)?.takeIf { it.status != AccountStatus.DISABLED } ?: return null
        if (memberService.findByAccount(group, account)?.status != MemberStatus.ACTIVE) return null
        return GroupAppointmentLink(account, group, appointment, invitation)
    }
}
