package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class GroupAppointmentPersonInfo(
    val account: AccountInfo,
    val answer: AppointmentAnswer,
)
