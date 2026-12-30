package de.sambalmueslie.openevent.core.module.worship.service.api

import java.time.LocalDateTime

data class WorshipPlan(
    val worship: Worship,
    val people: List<WorshipPerson>,
    val names: Map<Long, String>,
    val entries: List<WorshipPlanEntry>,
    val finish: LocalDateTime,
    val minutes: Int,
)
