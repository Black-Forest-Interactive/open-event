package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.ticket.TicketScanPermission
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueRepository
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import jakarta.inject.Singleton

@Singleton
class EventVenueTicketScanPermission(
    private val repository: EventVenueRepository,
    private val venueService: VenueCrudService,
    private val roomService: RoomCrudService,
    private val siteService: SiteCrudService,
    private val moduleService: ModuleService,
) : TicketScanPermission {

    override fun canScan(event: Event, account: Account): Boolean {
        if (!moduleService.isEnabled(SiteModule.KEY)) return false
        val relation = repository.findById(event.id).orElse(null) ?: return canScanAnywhere(account)
        val venue = venueService.get(relation.venueId) ?: return false
        val room = roomService.get(venue.roomId) ?: return false
        val site = siteService.get(room.siteId) ?: return false
        return site.status == SiteStatus.ACTIVE && siteService.hasRole(site, account, SiteRole.TICKET_SCAN)
    }

    private fun canScanAnywhere(account: Account): Boolean {
        return siteService.getActiveSites(account).values.any { SiteRole.TICKET_SCAN in it }
    }
}
