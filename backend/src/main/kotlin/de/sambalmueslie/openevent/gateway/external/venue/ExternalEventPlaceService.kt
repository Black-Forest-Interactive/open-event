package de.sambalmueslie.openevent.gateway.external.venue

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.share.ShareCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.eventvenue.EventPlaceService
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventPlaceInfo
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHold
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldResult
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class ExternalEventPlaceService(
    private val service: EventPlaceService,
    private val eventService: EventCrudService,
    private val shareService: ShareCrudService,
    private val registrationService: RegistrationCrudService,
    private val settingsService: TicketSettingsService,
) {

    fun get(id: String): EventPlaceInfo? {
        return getEvent(id)?.let { service.getInfo(it) }
    }

    fun hold(id: String, request: SeatHoldRequest): SeatHoldResult? {
        val event = getEvent(id) ?: return null
        val registration = registrationService.findByEvent(event)?.takeIf { it.ticketsEnabled } ?: return null
        if (event.status != EventStatus.ACTIVE) throw InvalidRequestException("Event is not available")
        return service.hold(event, request, settingsService.getMaxSize(registration))
    }

    fun release(id: String, token: String): SeatHold? {
        return getEvent(id)?.let { service.release(it, token) }
    }

    private fun getEvent(id: String): Event? {
        val share = shareService.get(id)?.takeIf { it.enabled } ?: return null
        return eventService.get(share.eventId)?.takeIf { it.published }
    }
}
