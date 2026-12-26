package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.account.api.AccountInfo
import de.sambalmueslie.openevent.core.member.api.MemberRole
import de.sambalmueslie.openevent.core.member.api.MemberStatus
import de.sambalmueslie.openevent.core.responsibility.api.Responsibility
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
)
