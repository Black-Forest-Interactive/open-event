package de.sambalmueslie.openevent.core.module.event.search.api

import java.time.LocalDate

data class DateHistogramEntry(
    val date: LocalDate,
    val amount: Long
)
