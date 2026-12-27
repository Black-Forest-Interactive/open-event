package de.sambalmueslie.openevent.core.module.event.search.api

import de.sambalmueslie.openevent.core.module.event.api.EventStatus

data class StatusAggregationEntry(
    val status: EventStatus,
    val amount: Long
)
