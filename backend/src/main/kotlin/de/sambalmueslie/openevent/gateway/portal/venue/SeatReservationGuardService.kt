package de.sambalmueslie.openevent.gateway.portal.venue

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketContact
import de.sambalmueslie.openevent.core.module.eventvenue.EventPlaceService
import de.sambalmueslie.openevent.core.module.eventvenue.SeatReservationCrudService
import de.sambalmueslie.openevent.core.module.eventvenue.SeatReservationService
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationChangeRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationPlaceRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.gateway.portal.event.EventGuardService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class SeatReservationGuardService(
    private val service: SeatReservationCrudService,
    private val reservationService: SeatReservationService,
    private val placeService: EventPlaceService,
    private val eventGuard: EventGuardService,
    audit: AuditService,
) {
    companion object {
        private const val PERMISSION_READ = "registration.read"
        private const val PERMISSION_WRITE = "registration.write"
        private val CLOSED = setOf(EventStatus.CANCELED, EventStatus.ENDED)
    }

    private val logger = audit.getLogger("APP Seat Reservation API")

    fun getAll(auth: Authentication, eventId: Long) =
        auth.checkPermission(PERMISSION_READ) { getSelectable(auth, eventId)?.let { (event) -> service.getAll(event) } }

    fun get(auth: Authentication, eventId: Long, id: Long) =
        auth.checkPermission(PERMISSION_READ) { getSelectable(auth, eventId)?.let { (event) -> service.get(event, id) } }

    fun create(auth: Authentication, eventId: Long, request: SeatReservationChangeRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event) = getEditable(auth, eventId) ?: return@checkPermission null
            logger.traceCreate(auth, request) { service.create(event, request) }
        }

    fun update(auth: Authentication, eventId: Long, id: Long, request: SeatReservationChangeRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event) = getEditable(auth, eventId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.UPDATE, id.toString(), request) { service.update(event, id, request) }
        }

    fun setPlaces(auth: Authentication, eventId: Long, id: Long, request: SeatReservationPlaceRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event, account) = getEditable(auth, eventId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_RESERVATION_PLACES_CHANGED, id.toString(), request) { reservationService.setPlaces(account, event, id, request) }
        }

    fun fill(auth: Authentication, eventId: Long, id: Long) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event, account) = getEditable(auth, eventId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_RESERVATION_PLACES_CHANGED, id.toString()) { reservationService.fill(account, event, id) }
        }

    fun issueTickets(auth: Authentication, eventId: Long, id: Long, request: TicketContact) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event, account) = getEditable(auth, eventId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_RESERVATION_TICKETS_ISSUED, id.toString(), request) { reservationService.issueTickets(account, event, id, request) }
        }

    fun delete(auth: Authentication, eventId: Long, id: Long) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event, account) = getEditable(auth, eventId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.DELETE, id.toString()) { reservationService.delete(account, event, id) }
        }

    private fun getEditable(auth: Authentication, eventId: Long): Pair<Event, Account>? {
        val result = getSelectable(auth, eventId) ?: return null
        if (result.first.status in CLOSED) throw InvalidRequestException("Event $eventId is closed")
        return result
    }

    private fun getSelectable(auth: Authentication, eventId: Long): Pair<Event, Account>? {
        return eventGuard.getIfAccessible(auth, eventId)?.takeIf { (event) -> placeService.isSelectable(event) }
    }
}
