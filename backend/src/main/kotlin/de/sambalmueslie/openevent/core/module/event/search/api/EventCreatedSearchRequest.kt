package de.sambalmueslie.openevent.core.module.event.search.api

import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest
import java.time.LocalDateTime

data class EventCreatedSearchRequest(
    val from: LocalDateTime?,
    val to: LocalDateTime?,
    val onlyPublishedEvents: Boolean,
    val onlyAvailableEvents: Boolean
) : SearchRequest