package de.sambalmueslie.openevent.core.module.worship.kids.api

import java.time.LocalDateTime

data class KidsAssignment(
    val id: Long,
    val appointmentId: Long,
    val responsibilityId: Long?,
    val accountId: Long?,
    val name: String,
    val amount: Int,
    val notified: LocalDateTime?,
    val reminded: LocalDateTime?,
)
