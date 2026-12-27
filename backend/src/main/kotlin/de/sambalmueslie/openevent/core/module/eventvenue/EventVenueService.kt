package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenue
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueAvailability
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueInfo
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueOption
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueData
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueRepository
import de.sambalmueslie.openevent.core.module.group.VenueAccessService
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.api.SiteStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.RoomStatus
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.api.VenueStatus
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import java.time.LocalDateTime

@Singleton
class EventVenueService(
    private val repository: EventVenueRepository,
    private val eventService: EventCrudService,
    private val siteService: SiteCrudService,
    private val roomService: RoomCrudService,
    private val venueService: VenueCrudService,
    private val layoutService: VenueLayoutCrudService,
    private val accessService: VenueAccessService,
    private val locationProvider: EventVenueLocationProvider,
    private val bookingService: EventVenueBookingService,
    private val timeProvider: TimeProvider,
) {

    fun get(event: Event): EventVenue? {
        return repository.findById(event.id).orElse(null)?.convert()
    }

    fun getInfo(event: Event, account: Account?): EventVenueInfo? {
        val relation = get(event) ?: return null
        val venue = venueService.get(relation.venueId) ?: return null
        val room = roomService.get(venue.roomId) ?: return null
        val site = siteService.get(room.siteId) ?: return null
        val address = siteService.getAddress(site) ?: return null
        val booking = if (event.owner.id == account?.id) bookingService.get(relation) else null
        return EventVenueInfo(venue, room, site, address, relation.layoutId?.let { layoutService.get(it) }, booking, booking != null && relation.bookingAdopted)
    }

    fun getOptions(account: Account): List<EventVenueOption> {
        return PageableSequence { siteService.getAll(it) }
            .filter { it.status == SiteStatus.ACTIVE }
            .sortedBy { it.name.lowercase() }
            .flatMap { getOptions(it, account) }
            .toList()
    }

    fun getAvailability(account: Account, venue: Venue, groupId: Long?, start: LocalDateTime, finish: LocalDateTime, event: Event?): EventVenueAvailability? {
        val room = roomService.get(venue.roomId) ?: return null
        val relation = event?.let { get(it) }
        if (relation?.venueId != venue.id && bookingService.getGroups(room, account).isEmpty()) return null
        return EventVenueAvailability(bookingService.isAvailable(account, room, groupId, start, finish, relation))
    }

    fun assign(actor: Account, event: Event, request: EventVenueChangeRequest): EventVenue {
        val existing = repository.findById(event.id).orElse(null)
        val venue = venueService.get(request.venueId) ?: throw InvalidRequestException("Cannot find venue ${request.venueId}")
        validateLayout(venue, request.layoutId)
        val (booking, adopted) = getReservation(actor, event, venue, request, existing?.convert())

        val timestamp = timeProvider.now()
        val result = if (existing == null) {
            repository.save(EventVenueData(event.id, venue.id, request.layoutId, booking.id, adopted, timestamp))
        } else {
            repository.update(existing.update(venue.id, request.layoutId, booking.id, adopted, timestamp))
        }
        locationProvider.getLocation(event)?.let { eventService.setLocation(actor, event.id, it) }
        return result.convert()
    }

    fun revoke(event: Event): EventVenue? {
        val existing = repository.findById(event.id).orElse(null) ?: return null
        bookingService.cancel(existing.convert())
        repository.delete(existing)
        return existing.convert()
    }

    fun updateLocations(actor: Account, site: Site) {
        val location = locationProvider.getLocation(site) ?: return
        val venueIds = venueService.getByRooms(roomService.get(site)).map { it.id }.toSet()
        if (venueIds.isEmpty()) return
        val eventIds = repository.findByVenueIdIn(venueIds).map { it.eventId }.toSet()
        val now = timeProvider.now()
        eventService.getByIds(eventIds).filter { it.finish > now }.forEach { eventService.setLocation(actor, it.id, location) }
    }

    private fun getOptions(site: Site, account: Account): List<EventVenueOption> {
        val address = siteService.getAddress(site) ?: return emptyList()
        val rooms = roomService.get(site).filter { it.status == RoomStatus.ACTIVE }
        val venues = venueService.getByRooms(rooms).filter { it.status == VenueStatus.ACTIVE && accessService.isVisible(it, account) }.associateBy { it.roomId }
        return rooms.mapNotNull { room ->
            val venue = venues[room.id] ?: return@mapNotNull null
            val groups = bookingService.getGroups(room, account).ifEmpty { return@mapNotNull null }
            EventVenueOption(venue, room, site, address, layoutService.get(venue), groups)
        }
    }

    private fun getReservation(actor: Account, event: Event, venue: Venue, request: EventVenueChangeRequest, existing: EventVenue?): EventVenueReservation {
        val previous = existing?.let { bookingService.get(it) }
        val unchanged = existing?.venueId == venue.id && (request.groupId == null || request.groupId == previous?.groupId)
        if (previous != null && unchanged && bookingService.isValid(existing, previous, event)) return EventVenueReservation(previous, existing.bookingAdopted)

        if (venue.status != VenueStatus.ACTIVE || !accessService.isVisible(venue, actor)) throw InvalidRequestException("Venue ${venue.id} is not available")
        val room = roomService.get(venue.roomId) ?: throw InvalidRequestException("Cannot find room ${venue.roomId}")
        return bookingService.book(actor, event, room, request.groupId, existing)
    }

    private fun validateLayout(venue: Venue, layoutId: Long?) {
        if (layoutId == null) return
        if (layoutService.get(layoutId)?.venueId != venue.id) throw InvalidRequestException("Layout $layoutId does not belong to venue ${venue.id}")
    }
}
