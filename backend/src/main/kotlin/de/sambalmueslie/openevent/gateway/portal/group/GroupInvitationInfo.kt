package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import java.time.LocalDateTime

data class GroupInvitationInfo(
    val groupId: Long,
    val type: GroupType,
    val title: String,
    val shortText: String,
    val site: String?,
    val invitedBy: AccountInfo?,
    val expires: LocalDateTime,
    val state: GroupInvitationState,
)
