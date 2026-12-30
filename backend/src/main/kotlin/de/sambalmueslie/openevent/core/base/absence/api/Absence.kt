package de.sambalmueslie.openevent.core.base.absence.api

import java.time.LocalDate

data class Absence(
    val id: Long,
    val accountId: Long,
    val start: LocalDate,
    val finish: LocalDate,
    val note: String,
)
