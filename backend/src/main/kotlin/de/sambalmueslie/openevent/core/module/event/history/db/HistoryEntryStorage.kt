package de.sambalmueslie.openevent.core.module.event.history.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.history.api.HistoryEntry
import de.sambalmueslie.openevent.core.module.event.history.api.HistoryEntryChangeRequest
import de.sambalmueslie.openevent.core.module.event.history.api.HistoryEntrySource
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import java.time.LocalDateTime

interface HistoryEntryStorage : Storage<Long, HistoryEntry, HistoryEntryChangeRequest> {
    fun create(request: HistoryEntryChangeRequest, event: Event, actor: Account): HistoryEntry
    fun create(request: HistoryEntryChangeRequest, event: Event, actor: Account, timestamp: LocalDateTime): HistoryEntry
    fun findByEvent(event: Event, pageable: Pageable): Page<HistoryEntry>
    fun findByEvents(eventIds: Set<Long>): List<HistoryEntry>

    fun findByEventAndActorOrSource(
        event: Event,
        account: Account,
        source: Set<HistoryEntrySource>,
        pageable: Pageable
    ): Page<HistoryEntry>

    fun getAllForAccountOrSource(
        account: Account,
        source: Set<HistoryEntrySource>,
        pageable: Pageable
    ): Page<HistoryEntry>

    fun deleteAll()
}
