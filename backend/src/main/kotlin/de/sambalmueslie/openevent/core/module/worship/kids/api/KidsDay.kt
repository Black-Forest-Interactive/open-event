package de.sambalmueslie.openevent.core.module.worship.kids.api

import java.time.LocalDate

data class KidsDay(
    val id: Long,
    val groupId: Long,
    val date: LocalDate,
    val theme: String,
    val program: String,
    val note: String,
    val canceled: Boolean,
)
