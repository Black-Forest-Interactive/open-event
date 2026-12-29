package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.registration.api.Registration
import de.sambalmueslie.openevent.core.module.event.ticket.TicketPlaceHandler
import de.sambalmueslie.openevent.core.module.event.ticket.api.Ticket
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketPlace
import de.sambalmueslie.openevent.core.module.event.ticket.api.TicketPlaceType
import de.sambalmueslie.openevent.core.module.eventvenue.api.EventPlaceInfo
import de.sambalmueslie.openevent.core.module.eventvenue.api.HeldPlace
import de.sambalmueslie.openevent.core.module.eventvenue.api.OccupiedSeat
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHold
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatHoldResult
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatSelection
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatState
import de.sambalmueslie.openevent.core.module.eventvenue.api.StandingAvailability
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventPlaceData
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventPlaceRepository
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueData
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventVenueRepository
import de.sambalmueslie.openevent.core.module.eventvenue.db.SeatHoldData
import de.sambalmueslie.openevent.core.module.eventvenue.db.SeatHoldRepository
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.venue.layout.VenueLayoutCrudService
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlock
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockType
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutPlan
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeatType
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

@Singleton
open class EventPlaceService(
    private val repository: EventPlaceRepository,
    private val holdRepository: SeatHoldRepository,
    private val venueRepository: EventVenueRepository,
    private val layoutService: VenueLayoutCrudService,
    private val moduleService: ModuleService,
    private val timeProvider: TimeProvider,
) : TicketPlaceHandler {

    companion object {
        private const val HOLD_MINUTES = 5L
        private const val CLAIM_MINUTES = 1L
    }

    open fun getInfo(event: Event): EventPlaceInfo? {
        val relation = venueRepository.findById(event.id).orElse(null)?.takeIf { isActive(it) } ?: return null
        val plan = getPlan(relation) ?: return null
        val holdIds = holdRepository.findByEventIdAndExpiresGreaterThan(event.id, timeProvider.now()).map { it.id }.toSet()
        val places = repository.findByEventId(event.id).filter { it.holdId == null || it.holdId in holdIds }
        val occupied = places.mapNotNull { place -> place.seatId?.let { OccupiedSeat(it, if (place.reservationId == null) SeatState.TAKEN else SeatState.RESERVED) } }
        val used = countStanding(places)
        val standing = plan.blocks.filter { it.type == VenueLayoutBlockType.STANDING }.map { block ->
            val capacity = SeatFinder.getStandingCapacity(block)
            StandingAvailability(block.id, capacity, maxOf(0, capacity - (used[block.id] ?: 0)))
        }
        return EventPlaceInfo(relation.seatSelection, plan, occupied, standing)
    }

    @Transactional
    open fun hold(event: Event, request: SeatHoldRequest, limit: Int): SeatHoldResult {
        val relation = lock(event.id) ?: throw InvalidRequestException("Event ${event.id} has no seat selection")
        val plan = getPlan(relation) ?: throw InvalidRequestException("Event ${event.id} has no layout")
        SeatFinder.validate(plan.blocks, request.seatIds, request.standing, 1..limit)

        val existing = request.token?.let { holdRepository.findByTokenAndEventId(it, event.id) }
        val others = repository.findByEventId(event.id).filter { existing == null || it.holdId != existing.id }
        val unavailableSeats = request.seatIds.toSet() intersect others.mapNotNull { it.seatId }.toSet()
        val used = countStanding(others)
        val capacities = plan.blocks.associate { it.id to SeatFinder.getStandingCapacity(it) }
        val unavailableBlocks = request.standing.filter { (used[it.blockId] ?: 0) + it.amount > (capacities[it.blockId] ?: 0) }.map { it.blockId }.toSet()
        if (unavailableSeats.isNotEmpty() || unavailableBlocks.isNotEmpty()) {
            return SeatHoldResult(existing?.let { convert(it) }, unavailableSeats, unavailableBlocks)
        }

        val timestamp = timeProvider.now()
        existing?.let { repository.deleteByHoldId(it.id) }
        val hold = existing ?: holdRepository.save(SeatHoldData(0, event.id, UUID.randomUUID().toString(), timestamp.plusMinutes(HOLD_MINUTES), timestamp))
        val blockIds = plan.blocks.flatMap { block -> block.seats.map { it.id to block.id } }.toMap()
        val places = request.seatIds.map { HeldPlace(blockIds.getValue(it), it) } + request.standing.flatMap { block -> List(block.amount) { HeldPlace(block.blockId, null) } }
        places.forEach { repository.save(EventPlaceData(0, event.id, it.blockId, it.seatId, holdId = hold.id, created = timestamp)) }
        return SeatHoldResult(convert(hold), emptySet(), emptySet())
    }

    open fun release(event: Event, token: String): SeatHold? {
        return release(event.id, token)
    }

    override fun release(registration: Registration, holdToken: String) {
        release(registration.eventId, holdToken)
    }

    override fun isHeld(registration: Registration, holdToken: String): Boolean {
        return holdRepository.findByTokenAndEventId(holdToken, registration.eventId)?.expires?.isAfter(timeProvider.now()) ?: false
    }

    @Transactional
    override fun claim(registration: Registration, holdToken: String?, amount: Long, required: Boolean, until: LocalDateTime?) {
        val relation = lock(registration.eventId) ?: return
        val complete = required && relation.seatSelection == SeatSelection.REQUIRED
        if (holdToken == null) {
            if (complete) throw InvalidRequestException("Places need to be selected")
            return
        }
        val hold = holdRepository.findByTokenAndEventId(holdToken, registration.eventId) ?: throw InvalidRequestException("Places are not held anymore")
        val places = repository.findByHoldIdOrderById(hold.id)
        if (places.isEmpty() || places.size > amount || (complete && places.size < amount)) throw InvalidRequestException("Selected places do not match the $amount tickets")
        val blockIds = getPlan(relation)?.blocks?.map { it.id }?.toSet() ?: emptySet()
        if (places.any { it.blockId !in blockIds }) throw InvalidRequestException("Selected places do not belong to the layout")
        hold.expires = maxOf(hold.expires, until ?: timeProvider.now().plusMinutes(CLAIM_MINUTES))
        holdRepository.update(hold)
    }

    @Transactional
    override fun issued(registration: Registration, tickets: List<Ticket>, holdToken: String?) {
        val relation = lock(registration.eventId) ?: return
        val timestamp = timeProvider.now()
        val hold = holdToken?.let { holdRepository.findByTokenAndEventId(it, registration.eventId) }
        val places = hold?.let { repository.findByHoldIdOrderById(it.id) }.orEmpty()
        tickets.zip(places).forEach { (ticket, place) -> repository.update(place.assign(ticket.id, timestamp)) }
        hold?.let { holdRepository.delete(it) }
        if (relation.seatSelection == SeatSelection.REQUIRED) assign(relation, tickets.drop(places.size))
    }

    override fun getPlaces(eventId: Long): Map<Long, TicketPlace>? {
        val relation = venueRepository.findById(eventId).orElse(null)?.takeIf { isActive(it) } ?: return null
        val blocks = getPlan(relation)?.blocks?.associateBy { it.id } ?: return null
        return repository.findByEventId(eventId).mapNotNull { place ->
            val ticketId = place.ticketId ?: return@mapNotNull null
            blocks[place.blockId]?.let { ticketId to createTicketPlace(it, place.seatId) }
        }.toMap()
    }

    private fun createTicketPlace(block: VenueLayoutBlock, seatId: Long?): TicketPlace {
        val seat = block.seats.find { it.id == seatId } ?: return TicketPlace(TicketPlaceType.STANDING, block.id, block.name)
        val type = if (seat.type == VenueLayoutSeatType.WHEELCHAIR) TicketPlaceType.WHEELCHAIR else TicketPlaceType.SEAT
        val separator = if (seat.rowLabel.lastOrNull()?.isDigit() == true) "/" else ""
        return TicketPlace(type, block.id, "${block.name} ${seat.rowLabel}$separator${seat.seatNumber}")
    }

    override fun getReservedPlaces(eventIds: Set<Long>): Map<Long, Long> {
        if (eventIds.isEmpty() || !moduleService.isEnabled(SiteModule.KEY)) return emptyMap()
        return repository.findByEventIdInListAndReservationIdIsNotNull(eventIds).groupingBy { it.eventId }.eachCount().mapValues { it.value.toLong() }
    }

    @Transactional
    override fun returned(ticketIds: Set<Long>) {
        if (ticketIds.isNotEmpty()) repository.deleteByTicketIdIn(ticketIds)
    }

    @Transactional
    open fun assignMissing(event: Event, tickets: List<Ticket>) {
        val relation = lock(event.id) ?: return
        val placed = repository.findByEventId(event.id).mapNotNull { it.ticketId }.toSet()
        tickets.filter { it.id !in placed }.groupBy { it.participantId }.values.forEach { assign(relation, it) }
    }

    @Transactional
    open fun clearHolds(event: Event) {
        holdRepository.deleteByEventId(event.id)
    }

    open fun isSelectable(event: Event): Boolean {
        return venueRepository.findById(event.id).orElse(null)?.let { isActive(it) } ?: false
    }

    open fun isBooked(event: Event): Boolean {
        return repository.existsByEventIdAndHoldIdIsNull(event.id)
    }

    open fun isBooked(layouts: List<VenueLayout>): Boolean {
        return layouts.isNotEmpty() && repository.countBookedByLayoutIds(layouts.map { it.id }.toSet()) > 0
    }

    private fun release(eventId: Long, token: String): SeatHold? {
        val hold = holdRepository.findByTokenAndEventId(token, eventId) ?: return null
        val result = convert(hold)
        holdRepository.delete(hold)
        return result
    }

    internal open fun lock(eventId: Long): EventVenueData? {
        venueRepository.lock(eventId) ?: return null
        val relation = venueRepository.findById(eventId).orElse(null)?.takeIf { isActive(it) } ?: return null
        holdRepository.deleteByEventIdAndExpiresLessThanEquals(eventId, timeProvider.now())
        return relation
    }

    private fun isActive(relation: EventVenueData): Boolean {
        return relation.seatSelection != SeatSelection.OFF && relation.layoutId != null && moduleService.isEnabled(SiteModule.KEY)
    }

    internal open fun getPlan(relation: EventVenueData): VenueLayoutPlan? {
        return relation.layoutId?.let { layoutService.get(it) }?.let { layoutService.getPlan(it) }
    }

    private fun assign(relation: EventVenueData, tickets: List<Ticket>) {
        if (tickets.isEmpty()) return
        val blocks = getPlan(relation)?.blocks ?: return
        val existing = repository.findByEventId(relation.eventId)
        val timestamp = timeProvider.now()
        val places = SeatFinder.find(blocks, existing.mapNotNull { it.seatId }.toSet(), countStanding(existing), tickets.size)
        tickets.zip(places).forEach { (ticket, place) ->
            repository.save(EventPlaceData(0, relation.eventId, place.blockId, place.seatId, ticketId = ticket.id, created = timestamp))
        }
    }

    private fun countStanding(places: List<EventPlaceData>): Map<Long, Int> {
        return places.filter { it.seatId == null }.groupingBy { it.blockId }.eachCount()
    }

    private fun convert(hold: SeatHoldData): SeatHold {
        val secondsLeft = maxOf(0, Duration.between(timeProvider.now(), hold.expires).seconds)
        return SeatHold(hold.token, hold.expires, secondsLeft, repository.findByHoldIdOrderById(hold.id).map { HeldPlace(it.blockId, it.seatId) })
    }
}
