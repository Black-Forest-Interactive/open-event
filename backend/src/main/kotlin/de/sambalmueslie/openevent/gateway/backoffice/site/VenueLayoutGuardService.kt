package de.sambalmueslie.openevent.gateway.backoffice.site

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.eventvenue.EventPlaceService
import de.sambalmueslie.openevent.core.module.eventvenue.EventVenueService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutCopyRequest
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class VenueLayoutGuardService(
    private val service: VenueLayoutCrudService,
    private val roomService: RoomCrudService,
    private val venueService: VenueCrudService,
    private val accountService: AccountCrudService,
    private val placeService: EventPlaceService,
    private val eventVenueService: EventVenueService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_ADMIN = "site.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Venue Layout API")

    fun getAll(auth: Authentication, id: Long, roomId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findVenue(id, roomId)?.let { service.get(it) } }

    fun get(auth: Authentication, id: Long, roomId: Long, layoutId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findLayout(id, roomId, layoutId)?.let { service.getPlan(it) } }

    fun getUsage(auth: Authentication, id: Long, roomId: Long, layoutId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { findLayout(id, roomId, layoutId)?.let { VenueUsage(eventVenueService.countUpcoming(it)) } }

    fun create(auth: Authentication, id: Long, roomId: Long, request: VenueLayoutChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = findVenue(id, roomId) ?: return@checkPermission null
            service.getPlan(logger.traceCreate(auth, request) { service.create(accountService.find(auth), venue, request) })
        }

    fun update(auth: Authentication, id: Long, roomId: Long, layoutId: Long, request: VenueLayoutChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val layout = findLayout(id, roomId, layoutId) ?: return@checkPermission null
            validateUnused(layout)
            service.getPlan(logger.traceUpdate(auth, request) { service.update(accountService.find(auth), layout.id, request) })
        }

    fun setDefault(auth: Authentication, id: Long, roomId: Long, layoutId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val layout = findLayout(id, roomId, layoutId) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.SITE_VENUE_LAYOUT_DEFAULT_CHANGED, layoutId.toString()) {
                service.setDefault(accountService.find(auth), layout)
            }
        }

    fun copy(auth: Authentication, id: Long, roomId: Long, layoutId: Long, request: VenueLayoutCopyRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = findVenue(id, roomId) ?: return@checkPermission null
            val layout = findLayout(venue, layoutId) ?: return@checkPermission null
            service.getPlan(logger.traceCreate(auth, request) { service.copy(accountService.find(auth), venue, layout, request) })
        }

    fun delete(auth: Authentication, id: Long, roomId: Long, layoutId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val layout = findLayout(id, roomId, layoutId) ?: return@checkPermission null
            validateUnused(layout)
            logger.traceDelete(auth) { service.delete(accountService.find(auth), layout.id) }
        }

    private fun validateUnused(layout: VenueLayout) {
        if (placeService.isBooked(listOf(layout))) throw InvalidRequestException("Places of layout ${layout.id} are already booked")
    }

    private fun findVenue(id: Long, roomId: Long): Venue? {
        return roomService.get(roomId)?.takeIf { it.siteId == id }?.let { venueService.findByRoom(it) }
    }

    private fun findLayout(id: Long, roomId: Long, layoutId: Long): VenueLayout? {
        return findVenue(id, roomId)?.let { findLayout(it, layoutId) }
    }

    private fun findLayout(venue: Venue, layoutId: Long): VenueLayout? {
        return service.get(layoutId)?.takeIf { it.venueId == venue.id }
    }
}
