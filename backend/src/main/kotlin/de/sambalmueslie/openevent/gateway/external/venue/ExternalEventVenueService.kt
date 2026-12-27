package de.sambalmueslie.openevent.gateway.external.venue

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.share.ShareCrudService
import de.sambalmueslie.openevent.core.module.eventvenue.EventVenueService
import jakarta.inject.Singleton

@Singleton
class ExternalEventVenueService(
    private val service: EventVenueService,
    private val eventService: EventCrudService,
    private val shareService: ShareCrudService,
) {

    fun get(id: String): PublicEventVenue? {
        val share = shareService.get(id)?.takeIf { it.enabled } ?: return null
        val event = eventService.get(share.eventId)?.takeIf { it.published } ?: return null
        return service.getInfo(event, null)?.let { PublicEventVenue(it.venue.name, it.site.name, it.room.name, it.room.label) }
    }
}
