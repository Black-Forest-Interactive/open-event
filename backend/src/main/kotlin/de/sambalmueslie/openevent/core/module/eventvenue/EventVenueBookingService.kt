package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.EventReservation
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventChangeRequest
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventVenue
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueRepository
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Provider
import jakarta.inject.Singleton
import java.time.LocalDateTime

@Singleton
class EventVenueBookingService(
    private val repository: EventVenueRepository,
    private val venueService: VenueCrudService,
    private val roomService: RoomCrudService,
    private val accessService: RoomAccessService,
    private val bookingService: Provider<RoomBookingCrudService>,
    private val eventService: Provider<EventCrudService>,
    private val accountService: AccountCrudService,
    private val timeProvider: TimeProvider,
) : EventReservation {

    companion object {
        private val ACTIVE = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
    }

    fun get(relation: EventVenue): RoomBooking? {
        return bookingService.get().get(relation.bookingId)
    }

    fun getGroups(room: Room, account: Account): List<Group> {
        return accessService.getBookableGroups(room, account)
    }

    fun isValid(relation: EventVenue, booking: RoomBooking, event: Event): Boolean {
        if (booking.status !in ACTIVE) return false
        return if (relation.bookingAdopted) covers(booking, event.start, event.finish) else booking.start == event.start && booking.finish == event.finish
    }

    fun isAvailable(actor: Account, room: Room, groupId: Long?, start: LocalDateTime, finish: LocalDateTime, relation: EventVenue?): Boolean {
        val current = relation?.let { get(it) }
        val account = current?.let { accountService.get(it.accountId) } ?: actor
        if (findOwn(account, room, groupId, start, finish, relation) != null) return true
        val replaced = current?.takeUnless { relation.bookingAdopted }
        return bookingService.get().get(room, start, finish).none { it.status == RoomBookingStatus.CONFIRMED && it.id != replaced?.id }
    }

    fun book(account: Account, event: Event, room: Room, groupId: Long?, relation: EventVenue?): EventVenueReservation {
        if (event.status == EventStatus.CANCELED) throw InvalidRequestException("Event ${event.id} is canceled")
        val own = findOwn(account, room, groupId, event.start, event.finish, relation)
        if (own != null) {
            relation?.let { cancel(it) }
            return EventVenueReservation(own, true)
        }
        val current = relation?.let { get(it) }
        val group = findGroup(getGroups(room, account), groupId, current?.groupId) ?: throw InvalidRequestException("No group to book room ${room.id}")
        val previous = current?.takeUnless { relation.bookingAdopted }
        val booking = bookingService.get().create(account, room, group, RoomBookingChangeRequest(event.title, event.start, event.finish), previous)
        return EventVenueReservation(booking, false)
    }

    fun cancel(relation: EventVenue) {
        if (relation.bookingAdopted) return
        val booking = get(relation)?.takeIf { it.status in ACTIVE } ?: return
        val account = accountService.get(booking.accountId) ?: return
        bookingService.get().cancel(account, booking)
    }

    override fun move(actor: Account, event: Event, request: EventChangeRequest) {
        if (request.start == event.start && request.finish == event.finish) return
        val data = repository.findById(event.id).orElse(null) ?: return
        val relation = data.convert()
        val booking = get(relation) ?: return
        val moved = event.copy(title = request.title, start = request.start, finish = request.finish, status = request.status)
        if (relation.bookingAdopted && isValid(relation, booking, moved)) return
        val account = accountService.get(booking.accountId) ?: return
        val room = venueService.get(relation.venueId)?.let { roomService.get(it.roomId) } ?: return
        val result = book(account, moved, room, booking.groupId, relation)
        repository.update(data.update(relation.venueId, relation.layoutId, result.booking.id, result.adopted, timeProvider.now()))
    }

    override fun release(actor: Account, event: Event) {
        repository.findById(event.id).orElse(null)?.let { cancel(it.convert()) }
    }

    private fun findGroup(groups: List<Group>, groupId: Long?, previousId: Long?): Group? {
        if (groupId != null) return groups.find { it.id == groupId }
        return groups.find { it.id == previousId } ?: groups.singleOrNull()
    }

    private fun findOwn(account: Account, room: Room, groupId: Long?, start: LocalDateTime, finish: LocalDateTime, relation: EventVenue?): RoomBooking? {
        val bookings = bookingService.get().getUpcoming(account)
            .filter { it.roomId == room.id && it.status in ACTIVE && covers(it, start, finish) && (groupId == null || it.groupId == groupId) }
        if (bookings.isEmpty()) return null
        val used = getUsed(bookings, start, finish, relation)
        val unused = bookings.filter { it.id !in used }
        return unused.find { it.status == RoomBookingStatus.CONFIRMED } ?: unused.find { bookingService.get().isAvailable(it) }
    }

    private fun getUsed(bookings: List<RoomBooking>, start: LocalDateTime, finish: LocalDateTime, relation: EventVenue?): Set<Long> {
        val relations = repository.findByBookingIdIn(bookings.map { it.id }.toSet())
        val others = relations.filter { it.eventId != relation?.eventId }.map { it.eventId }.toSet()
        val overlapping = eventService.get().getByIds(others)
            .filter { it.status != EventStatus.CANCELED && it.start < finish && it.finish > start }.map { it.id }.toSet()
        return relations.filter { !it.bookingAdopted || it.eventId in overlapping }.map { it.bookingId }.toSet()
    }

    private fun covers(booking: RoomBooking, start: LocalDateTime, finish: LocalDateTime): Boolean {
        return !booking.start.isAfter(start) && !booking.finish.isBefore(finish)
    }
}
