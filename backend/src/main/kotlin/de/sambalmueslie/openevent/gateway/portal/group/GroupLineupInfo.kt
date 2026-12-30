package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class GroupLineupInfo(
    val groupId: Long,
    val title: String,
    val leaders: List<AccountInfo>,
    val memberCount: Int,
    val canManage: Boolean,
    val canMail: Boolean,
    val appointments: List<GroupAppointmentInfo>,
)
