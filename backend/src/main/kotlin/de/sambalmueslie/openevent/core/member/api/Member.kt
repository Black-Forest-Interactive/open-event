package de.sambalmueslie.openevent.core.member.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Member(
    override val id: Long,
    val accountId: Long,
    val groupId: Long,
    val role: MemberRole,
    val status: MemberStatus,
    val note: String,
    val sharePhone: Boolean,
    val shareEmail: Boolean,
    val addressId: Long?,
) : BusinessObject<Long>
