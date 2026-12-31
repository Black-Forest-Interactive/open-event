package de.sambalmueslie.openevent.gateway.portal.venue

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.eventvenue.EventVenueService
import de.sambalmueslie.openevent.core.module.eventvenue.api.BookingSlot
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.gateway.portal.event.EventGuardService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDateTime

@Singleton
class EventVenueGuardService(
    private val service: EventVenueService,
    private val venueService: VenueCrudService,
    private val eventGuard: EventGuardService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_READ = "event.read"
        private const val PERMISSION_WRITE = "event.write"
    }

    private val logger = audit.getLogger("APP Event Venue API")

    fun getOptions(auth: Authentication) = auth.checkPermission(PERMISSION_WRITE) { service.getOptions(accountService.find(auth)) }

    fun getAvailability(auth: Authentication, id: Long, start: LocalDateTime, finish: LocalDateTime, groupId: Long?, eventId: Long?, setupMinutes: Int?, teardownMinutes: Int?) =
        auth.checkPermission(PERMISSION_WRITE) {
            val venue = venueService.get(id) ?: return@checkPermission null
            val event = eventId?.let { eventGuard.getIfAccessible(auth, it)?.first ?: return@checkPermission null }
            service.getAvailability(accountService.find(auth), venue, groupId, BookingSlot.create(start, finish, setupMinutes ?: 0, teardownMinutes ?: 0), event)
        }

    fun get(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_READ) { eventGuard.getReadable(auth, id)?.let { service.getInfo(it, accountService.find(auth)) } }

    fun assign(auth: Authentication, id: Long, request: EventVenueChangeRequest) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event, account) = eventGuard.getIfAccessible(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_VENUE_CHANGED, id.toString(), request) { service.assign(account, event, request) }
            service.getInfo(event, account)
        }

    fun revoke(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_WRITE) {
            val (event) = eventGuard.getIfAccessible(auth, id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_VENUE_REMOVED, id.toString()) { service.revoke(event) }
        }
}
