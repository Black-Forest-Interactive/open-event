package de.sambalmueslie.openevent.core.module.group.invitation.api

import java.time.LocalDateTime

data class GroupInvitation(
    val groupId: Long,
    val token: String,
    val accountId: Long,
    val created: LocalDateTime,
    val expires: LocalDateTime,
)
