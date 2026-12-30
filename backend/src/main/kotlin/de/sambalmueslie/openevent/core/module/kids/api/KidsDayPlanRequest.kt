package de.sambalmueslie.openevent.core.module.kids.api

import java.time.LocalDate

data class KidsDayPlanRequest(
    val from: LocalDate,
    val until: LocalDate,
    val services: List<KidsServiceChangeRequest>,
)
