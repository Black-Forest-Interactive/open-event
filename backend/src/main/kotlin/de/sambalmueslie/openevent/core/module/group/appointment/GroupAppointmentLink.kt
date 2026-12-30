package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.platform.account.api.Account

data class GroupAppointmentLink(
    val account: Account,
    val group: Group,
    val appointment: GroupAppointment,
    val invitation: AppointmentInvitation,
)
