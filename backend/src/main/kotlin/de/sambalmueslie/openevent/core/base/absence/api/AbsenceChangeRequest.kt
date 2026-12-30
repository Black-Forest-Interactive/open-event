package de.sambalmueslie.openevent.core.base.absence.api

import java.time.LocalDate

data class AbsenceChangeRequest(
    val start: LocalDate,
    val finish: LocalDate,
    val note: String = "",
)
