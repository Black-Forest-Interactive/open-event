package de.sambalmueslie.openevent.gateway.portal.kids

import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo

data class KidsMusicMemberInfo(
    val account: AccountInfo,
    val role: MemberRole,
    val responsibilities: List<Responsibility>,
)
