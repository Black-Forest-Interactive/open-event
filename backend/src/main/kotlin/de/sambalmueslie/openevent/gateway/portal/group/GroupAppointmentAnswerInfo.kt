package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import java.time.LocalDateTime

data class GroupAppointmentAnswerInfo(
    val account: AccountInfo,
    val answer: AppointmentAnswer,
    val answered: LocalDateTime?,
)
