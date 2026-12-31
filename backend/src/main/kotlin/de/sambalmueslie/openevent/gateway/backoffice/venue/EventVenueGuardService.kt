package de.sambalmueslie.openevent.gateway.backoffice.venue

import de.sambalmueslie.openevent.core.checkPermission
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.eventvenue.EventVenueService
import de.sambalmueslie.openevent.core.module.eventvenue.api.BookingSlot
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDateTime

@Singleton
class EventVenueGuardService(
    private val service: EventVenueService,
    private val venueService: VenueCrudService,
    private val eventService: EventCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    companion object {
        private const val PERMISSION_ADMIN = "event.admin"
    }

    private val logger = audit.getLogger("BACKOFFICE Event Venue API")

    fun getOptions(auth: Authentication, accountId: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { accountService.get(accountId)?.let { service.getOptions(it) } }

    fun getAvailability(auth: Authentication, id: Long, accountId: Long, start: LocalDateTime, finish: LocalDateTime, groupId: Long?, eventId: Long?, setupMinutes: Int?, teardownMinutes: Int?) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val venue = venueService.get(id) ?: return@checkPermission null
            val account = accountService.get(accountId) ?: return@checkPermission null
            val event = eventId?.let { eventService.get(it) ?: return@checkPermission null }
            service.getAvailability(account, venue, groupId, BookingSlot.create(start, finish, setupMinutes ?: 0, teardownMinutes ?: 0), event)
        }

    fun get(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) { getEvent(id)?.let { (event, owner) -> service.getInfo(event, owner) } }

    fun assign(auth: Authentication, id: Long, request: EventVenueChangeRequest) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val (event, owner) = getEvent(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_VENUE_CHANGED, id.toString(), request) { service.assign(owner, event, request) }
            service.getInfo(event, owner)
        }

    fun revoke(auth: Authentication, id: Long) =
        auth.checkPermission(PERMISSION_ADMIN) {
            val event = eventService.get(id) ?: return@checkPermission null
            logger.traceAction(auth, AuditAction.EVENT_VENUE_REMOVED, id.toString()) { service.revoke(event) }
        }

    private fun getEvent(id: Long): Pair<Event, Account>? {
        val event = eventService.get(id) ?: return null
        return accountService.get(event.owner.id)?.let { Pair(event, it) }
    }
}
