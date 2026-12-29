package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.common.PageableSequence
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketStatus
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenue
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueAvailability
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueChangeRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueInfo
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenueOption
import de.sambalmueslie.openevent.core.module.eventvenue.api.LayoutCapacity
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatSelection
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
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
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
    private val placeService: EventPlaceService,
    private val registrationService: RegistrationCrudService,
    private val ticketService: TicketService,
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
        val layout = relation.layoutId?.let { layoutService.get(it) }
        return EventVenueInfo(
            venue,
            room,
            site,
            address,
            layout,
            layout?.let { getCapacity(it) },
            booking,
            booking != null && relation.bookingAdopted,
            relation.seatSelection,
            placeService.isBooked(event),
        )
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
        val seatSelection = request.seatSelection ?: existing?.seatSelection?.takeIf { request.layoutId != null } ?: SeatSelection.OFF
        val changed = existing != null && (existing.layoutId != request.layoutId || (existing.seatSelection != seatSelection && seatSelection == SeatSelection.OFF))
        if (changed && placeService.isBooked(event)) throw InvalidRequestException("Places of event ${event.id} are already booked")
        validateSeatSelection(event, request.layoutId, seatSelection)
        val (booking, adopted) = getReservation(actor, event, venue, request, existing?.convert())

        val timestamp = timeProvider.now()
        val result = if (existing == null) {
            repository.save(EventVenueData(event.id, venue.id, request.layoutId, booking.id, adopted, seatSelection, timestamp))
        } else {
            repository.update(existing.update(venue.id, request.layoutId, booking.id, adopted, timestamp, seatSelection))
        }
        if (changed) placeService.clearHolds(event)
        if (seatSelection == SeatSelection.REQUIRED) assignPlaces(event)
        locationProvider.getLocation(event)?.let { eventService.setLocation(actor, event.id, it) }
        return result.convert()
    }

    fun revoke(event: Event): EventVenue? {
        val existing = repository.findById(event.id).orElse(null) ?: return null
        if (placeService.isBooked(event)) throw InvalidRequestException("Places of event ${event.id} are already booked")
        placeService.clearHolds(event)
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
            val layouts = layoutService.get(venue)
            EventVenueOption(venue, room, site, address, layouts, layouts.map { getCapacity(it) }, groups)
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

    private fun getCapacity(layout: VenueLayout): LayoutCapacity {
        val blocks = layoutService.getPlan(layout).blocks
        return LayoutCapacity(layout.id, SeatFinder.getSeatCapacity(blocks), blocks.sumOf { SeatFinder.getStandingCapacity(it) })
    }

    private fun assignPlaces(event: Event) {
        val registration = registrationService.findByEvent(event) ?: return
        placeService.assignMissing(event, ticketService.get(registration).filter { it.status == TicketStatus.VALID })
    }

    private fun validateSeatSelection(event: Event, layoutId: Long?, seatSelection: SeatSelection) {
        if (seatSelection == SeatSelection.OFF) return
        val layout = layoutId?.let { layoutService.get(it) } ?: throw InvalidRequestException("Seat selection needs a layout")
        val registration = registrationService.findByEvent(event)?.takeIf { it.ticketsEnabled } ?: throw InvalidRequestException("Seat selection needs tickets")
        if (seatSelection != SeatSelection.REQUIRED) return
        val capacity = getCapacity(layout).let { it.seats + it.standing }
        if (registration.maxGuestAmount > capacity) throw InvalidRequestException("Layout ${layout.id} has only $capacity places")
    }

    private fun validateLayout(venue: Venue, layoutId: Long?) {
        if (layoutId == null) return
        if (layoutService.get(layoutId)?.venueId != venue.id) throw InvalidRequestException("Layout $layoutId does not belong to venue ${venue.id}")
    }
}
