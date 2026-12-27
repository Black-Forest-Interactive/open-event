package de.sambalmueslie.openevent.core.module.group.member.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDateTime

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
    val shareBirthday: Boolean,
    val created: LocalDateTime,
) : BusinessObject<Long>
