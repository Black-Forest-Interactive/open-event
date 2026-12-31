package de.sambalmueslie.openevent.gateway.backoffice.group

import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class GroupMemberEntry(
    val id: Long,
    val account: AccountInfo,
    val role: MemberRole,
    val status: MemberStatus,
    val withoutLogin: Boolean,
    val lastLeader: Boolean,
)
