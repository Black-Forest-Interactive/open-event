package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.location.EventLocationProvider
import de.sambalmueslie.openevent.core.module.event.location.api.LocationChangeRequest
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueRepository
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import jakarta.inject.Singleton

@Singleton
class EventVenueLocationProvider(
    private val repository: EventVenueRepository,
    private val venueService: VenueCrudService,
    private val roomService: RoomCrudService,
    private val siteService: SiteCrudService,
) : EventLocationProvider {

    companion object {
        private const val UNLIMITED = -1
    }

    override fun getLocation(event: Event): LocationChangeRequest? {
        val relation = repository.findById(event.id).orElse(null) ?: return null
        val venue = venueService.get(relation.venueId) ?: return null
        val room = roomService.get(venue.roomId) ?: return null
        val site = siteService.get(room.siteId) ?: return null
        return getLocation(site)
    }

    fun getLocation(site: Site): LocationChangeRequest? {
        val address = siteService.getAddress(site) ?: return null
        return LocationChangeRequest(
            address.street,
            address.streetNumber,
            address.zip,
            address.city,
            address.country,
            address.additionalInfo,
            address.lat,
            address.lon,
            UNLIMITED,
            publicAddress = true,
        )
    }
}
