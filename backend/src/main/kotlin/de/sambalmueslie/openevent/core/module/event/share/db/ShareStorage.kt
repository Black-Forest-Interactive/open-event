package de.sambalmueslie.openevent.core.module.event.share.db

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.share.api.Share
import de.sambalmueslie.openevent.core.module.event.share.api.ShareChangeRequest

interface ShareStorage : Storage<String, Share, ShareChangeRequest> {
    fun create(event: Event, request: ShareChangeRequest): Share

    fun setEnabled(id: String, value: PatchRequest<Boolean>): Share?
    fun findByEvent(event: Event): Share?
    fun findByEventIds(eventIds: Set<Long>): List<Share>
    fun findByEventId(eventId: Long): Share?
}