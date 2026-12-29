package de.sambalmueslie.openevent.gateway.portal.venue

import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketSettingsService
import de.sambalmueslie.openevent.core.module.eventvenue.EventPlaceService
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldRequest
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.gateway.portal.event.EventGuardService
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class EventPlaceGuardService(
    private val service: EventPlaceService,
    private val eventGuard: EventGuardService,
    private val registrationService: RegistrationCrudService,
    private val settingsService: TicketSettingsService,
) {
    companion object {
        private const val PERMISSION_READ = "registration.read"
        private const val PERMISSION_WRITE = "registration.write"
        private val CLOSED = setOf(EventStatus.CANCELED, EventStatus.ENDED)
    }

    fun get(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) { eventGuard.getReadable(auth, id)?.let { service.getInfo(it) } }

    fun hold(auth: Authentication, id: Long, request: SeatHoldRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val event = eventGuard.getReadable(auth, id) ?: return@checkPermission null
            val registration = registrationService.findByEvent(event)?.takeIf { it.ticketsEnabled } ?: return@checkPermission null
            if (event.status in CLOSED) throw InvalidRequestException("Event ${event.id} is closed")
            service.hold(event, request, settingsService.getMaxSize(registration))
        }

    fun release(auth: Authentication, id: Long, token: String) =
        auth.checkPermission(PERMISSION_WRITE) { eventGuard.getReadable(auth, id)?.let { service.release(it, token) } }
}
