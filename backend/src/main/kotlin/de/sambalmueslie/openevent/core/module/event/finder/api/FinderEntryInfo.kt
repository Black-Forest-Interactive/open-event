package de.sambalmueslie.openevent.core.module.event.finder.api

import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchEntry
import java.time.LocalDateTime

data class FinderEntryInfo(
    val entry: EventSearchEntry,
    val answer: FinderAnswer,
    val timestamp: LocalDateTime,
)
