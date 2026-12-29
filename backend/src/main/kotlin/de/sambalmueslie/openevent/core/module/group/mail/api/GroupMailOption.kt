package de.sambalmueslie.openevent.core.module.group.mail.api

import java.time.LocalDateTime

data class GroupMailOption(
    val target: GroupMailTarget,
    val amount: Int,
    val appointmentId: Long? = null,
    val title: String? = null,
    val start: LocalDateTime? = null,
)
