package de.sambalmueslie.openevent.core.module.event.finder.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.finder.api.Finder
import de.sambalmueslie.openevent.core.module.event.finder.api.FinderAnswer
import de.sambalmueslie.openevent.core.module.event.finder.api.FinderChangeRequest
import de.sambalmueslie.openevent.core.module.event.finder.api.FinderEntry
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable

interface FinderStorage : Storage<Long, Finder, FinderChangeRequest> {
    fun create(request: FinderChangeRequest, owner: Account): Finder

    fun updateEntry(finder: Finder, event: Event, answer: FinderAnswer): FinderEntry
    fun deleteEntry(finder: Finder, event: Event)
    fun deleteEntries(finder: Finder)

    fun getEntries(finder: Finder): List<FinderEntry>

    fun deleteByEvent(eventId: Long)

    fun findByOwner(owner: Account, pageable: Pageable): Page<Finder>

}