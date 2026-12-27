package de.sambalmueslie.openevent.core.module.group.search.api

import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus

data class MemberSearchEntry(
    val id: String,
    val groupId: Long,
    val groupTitle: String,
    val accountId: Long,
    val role: MemberRole,
    val status: MemberStatus,
    val note: String,

    val name: String,
    val firstName: String,
    val lastName: String,

    val email: String,
    val phone: String,
    val mobile: String,
    val shareEmail: Boolean,
    val sharePhone: Boolean,
)
