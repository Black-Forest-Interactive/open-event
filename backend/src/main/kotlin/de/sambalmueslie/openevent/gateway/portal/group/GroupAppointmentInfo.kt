package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentAnswer
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentReminder
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentStatus
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentType
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import java.time.LocalDate
import java.time.LocalDateTime

data class GroupAppointmentInfo(
    val id: Long,
    val groupId: Long,
    val title: String,
    val message: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
    val location: String,
    val room: GroupAppointmentRoomInfo?,
    val needed: Int?,
    val respondUntil: LocalDate?,
    val maybeAllowed: Boolean,
    val askAgain: Boolean,
    val reminder: AppointmentReminder,
    val status: AppointmentStatus,
    val invitedBy: AccountInfo?,
    val type: GroupAppointmentType,
    val allMembers: Boolean,
    val yes: Int,
    val maybe: Int,
    val no: Int,
    val open: Int,
    val askable: Int,
    val ownAnswer: AppointmentAnswer?,
    val ownReminder: AppointmentReminder?,
    val service: GroupAppointmentServiceInfo?,
    val songs: Int,
    val tasks: List<GroupAppointmentTaskInfo>,
    val unassigned: List<GroupAppointmentPersonInfo>,
    val canAnswer: Boolean,
    val canManage: Boolean,
)
