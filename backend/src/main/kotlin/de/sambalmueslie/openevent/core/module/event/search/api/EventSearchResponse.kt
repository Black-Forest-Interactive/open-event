package de.sambalmueslie.openevent.core.module.event.search.api

import de.sambalmueslie.openevent.core.platform.search.api.SearchResponse
import io.micronaut.data.model.Page

data class EventSearchResponse(
    override val result: Page<EventSearchEntry>,
    val dateHistogram: List<DateHistogramEntry>,
    val statusAggregation: List<StatusAggregationEntry>
) : SearchResponse<EventSearchEntry>
