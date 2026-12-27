package de.sambalmueslie.openevent.core.module.event.history.api

import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchEntry

data class HistoryEventInfo(
    val event: EventSearchEntry,
    val entries: List<HistoryEntry>
)
