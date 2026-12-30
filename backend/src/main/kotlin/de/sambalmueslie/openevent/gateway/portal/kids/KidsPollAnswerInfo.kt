package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class KidsPollAnswerInfo(
    val account: AccountInfo,
    val answer: AppointmentAnswer,
    val assigned: Boolean,
    val absent: Boolean,
)
