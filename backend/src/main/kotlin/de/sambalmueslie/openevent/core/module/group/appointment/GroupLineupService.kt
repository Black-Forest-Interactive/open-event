package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.module.group.GroupAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.module.group.task.GroupTaskService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class GroupLineupService(
    private val accessService: GroupAccessService,
    private val appointmentService: GroupAppointmentService,
    private val taskService: GroupTaskService,
) {

    fun getTeams(account: Account, readAll: Boolean): List<Group> {
        return accessService.getInvolved(account, readAll).filter { it.type == GroupType.TEAM && hasLineup(it) }.sortedBy { it.title.lowercase() }
    }

    fun getAppointments(group: Group): List<GroupAppointment> {
        return appointmentService.getUpcoming(group).filter { it.type != GroupAppointmentType.GENERAL }
    }

    private fun hasLineup(group: Group) = taskService.get(group.id).isNotEmpty() || getAppointments(group).isNotEmpty()
}
