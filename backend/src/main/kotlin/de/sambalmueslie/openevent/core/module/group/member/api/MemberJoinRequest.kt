package de.sambalmueslie.openevent.core.module.group.member.api

data class MemberJoinRequest(
    val note: String,
    val sharePhone: Boolean,
    val shareEmail: Boolean,
    val addressId: Long? = null,
    val shareBirthday: Boolean = false,
)
