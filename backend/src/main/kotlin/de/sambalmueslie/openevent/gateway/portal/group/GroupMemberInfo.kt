package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import java.time.LocalDate
import java.time.LocalDateTime

data class GroupMemberInfo(
    val id: Long,
    val account: AccountInfo,
    val role: MemberRole,
    val status: MemberStatus,
    val note: String,
    val phone: String,
    val mobile: String,
    val joined: LocalDateTime,
    val birthday: LocalDate?,
    val meetingPlace: GroupMeetingPlace?,
    val responsibilities: List<Responsibility>,
    val canChangeRole: Boolean,
    val canChangeResponsibilities: Boolean,
    val canRemove: Boolean,
    val withoutLogin: Boolean,
)
