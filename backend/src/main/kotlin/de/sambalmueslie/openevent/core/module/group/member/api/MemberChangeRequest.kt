package de.sambalmueslie.openevent.core.module.group.member.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class MemberChangeRequest(
    val role: MemberRole,
    val status: MemberStatus,
    val note: String,
    val sharePhone: Boolean,
    val shareEmail: Boolean,
    val addressId: Long?,
    val shareBirthday: Boolean = false,
) : BusinessObjectChangeRequest
