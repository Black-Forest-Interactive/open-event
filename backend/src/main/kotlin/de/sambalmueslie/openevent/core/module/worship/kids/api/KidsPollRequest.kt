package de.sambalmueslie.openevent.core.module.worship.kids.api

import java.time.LocalDate

data class KidsPollRequest(
    val from: LocalDate,
    val until: LocalDate,
    val respondUntil: LocalDate,
)
