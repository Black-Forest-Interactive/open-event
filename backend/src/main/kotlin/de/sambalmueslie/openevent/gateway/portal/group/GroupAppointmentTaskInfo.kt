package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility

data class GroupAppointmentTaskInfo(
    val responsibility: Responsibility,
    val needed: Int,
    val confirmed: Int,
    val people: List<GroupAppointmentPersonInfo>,
)
