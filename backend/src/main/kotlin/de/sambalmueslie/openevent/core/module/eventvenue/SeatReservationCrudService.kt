package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.ticket.TicketService
import de.sambalmueslie.openevent.core.module.eventvenue.api.HeldPlace
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservation
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationChangeRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationPlaceRequest
import de.sambalmueslie.openevent.core.module.eventvenue.api.SeatReservationPlaceResult
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventPlaceData
import de.sambalmueslie.openevent.core.module.eventvenue.db.EventPlaceRepository
import de.sambalmueslie.openevent.core.module.eventvenue.db.SeatHoldData
import de.sambalmueslie.openevent.core.module.eventvenue.db.SeatHoldRepository
import de.sambalmueslie.openevent.core.module.eventvenue.db.SeatReservationData
import de.sambalmueslie.openevent.core.module.eventvenue.db.SeatReservationRepository
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.util.UUID

@Singleton
open class SeatReservationCrudService(
    private val repository: SeatReservationRepository,
    private val placeRepository: EventPlaceRepository,
    private val holdRepository: SeatHoldRepository,
    private val placeService: EventPlaceService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val MAX_AMOUNT = 10_000
        private const val HOLD_MINUTES = 5L
    }

    open fun getAll(event: Event): List<SeatReservation> {
        val places = placeRepository.findByEventId(event.id).sortedBy { it.id }.groupBy { it.reservationId }
        return repository.findByEventIdOrderById(event.id).map { it.convert(convert(places[it.id].orEmpty())) }
    }

    open fun get(event: Event, id: Long): SeatReservation? {
        return repository.findByIdAndEventId(id, event.id)?.let { convert(it) }
    }

    open fun create(event: Event, request: SeatReservationChangeRequest): SeatReservation {
        validate(request)
        return repository.save(SeatReservationData(0, event.id, request.name.trim(), request.amount, timeProvider.now())).convert(emptyList())
    }

    open fun update(event: Event, id: Long, request: SeatReservationChangeRequest): SeatReservation? {
        validate(request)
        val existing = repository.findByIdAndEventId(id, event.id) ?: return null
        return convert(repository.update(existing.update(request, timeProvider.now())))
    }

    open fun delete(event: Event, id: Long): SeatReservation? {
        val existing = repository.findByIdAndEventId(id, event.id) ?: return null
        val result = convert(existing)
        repository.delete(existing)
        return result
    }

    @Transactional
    open fun setPlaces(event: Event, id: Long, request: SeatReservationPlaceRequest, free: Long): SeatReservationPlaceResult? {
        val plan = placeService.lock(event.id)?.let { placeService.getPlan(it) } ?: return null
        val reservation = repository.findByIdAndEventId(id, event.id) ?: return null
        SeatFinder.validate(plan.blocks, request.seatIds, request.standing, 0..MAX_AMOUNT)

        val seatIds = request.seatIds.toSet()
        val (own, others) = placeRepository.findByEventId(event.id).partition { it.reservationId == id }
        val requested = others.filter { it.seatId in seatIds }
        val unavailableSeats = requested.filter { it.reservationId == null }.mapNotNull { it.seatId }.toSet()
        val used = others.filter { it.seatId == null }.groupingBy { it.blockId }.eachCount()
        val capacities = plan.blocks.associate { it.id to SeatFinder.getStandingCapacity(it) }
        val unavailableBlocks = request.standing.filter { (used[it.blockId] ?: 0) + it.amount > (capacities[it.blockId] ?: 0) }.map { it.blockId }.toSet()
        if (unavailableSeats.isNotEmpty() || unavailableBlocks.isNotEmpty()) return SeatReservationPlaceResult(convert(reservation), unavailableSeats, unavailableBlocks)

        val blockIds = plan.blocks.flatMap { block -> block.seats.map { it.id to block.id } }.toMap()
        val places = request.seatIds.map { HeldPlace(blockIds.getValue(it), it) } + request.standing.flatMap { block -> List(block.amount) { HeldPlace(block.blockId, null) } }
        validateFree(places.size - own.size - requested.size, free)
        val replaced = (own + requested).map { it.id }.toSet()
        if (replaced.isNotEmpty()) placeRepository.deleteByIdIn(replaced)
        savePlaces(reservation, places)
        return SeatReservationPlaceResult(convert(reservation), emptySet(), emptySet())
    }

    @Transactional
    open fun fill(event: Event, id: Long, free: Long): SeatReservation? {
        val plan = placeService.lock(event.id)?.let { placeService.getPlan(it) } ?: return null
        val reservation = repository.findByIdAndEventId(id, event.id) ?: return null
        val existing = placeRepository.findByEventId(event.id)
        val missing = reservation.amount - existing.count { it.reservationId == id }
        if (missing <= 0) return convert(reservation)
        val places = SeatFinder.findGroup(plan.blocks, existing.mapNotNull { it.seatId }.toSet(), missing)
        validateFree(places.size, free)
        savePlaces(reservation, places)
        return convert(reservation)
    }

    @Transactional
    open fun hold(event: Event, id: Long): SeatReservationHold? {
        placeService.lock(event.id) ?: return null
        val reservation = repository.findByIdAndEventId(id, event.id) ?: return null
        val places = placeRepository.findByReservationIdOrderById(id)
        if (places.isEmpty() || places.any { it.holdId != null }) throw InvalidRequestException("Reservation $id has no places to issue")
        val timestamp = timeProvider.now()
        val hold = holdRepository.save(SeatHoldData(0, event.id, UUID.randomUUID().toString(), timestamp.plusMinutes(HOLD_MINUTES), timestamp))
        places.forEach { placeRepository.update(it.hold(hold.id, timestamp)) }
        return SeatReservationHold(convert(reservation), hold.token)
    }

    @Transactional
    open fun release(event: Event, hold: SeatReservationHold) {
        val existing = holdRepository.findByTokenAndEventId(hold.token, event.id) ?: return
        placeRepository.findByHoldIdOrderById(existing.id).forEach { placeRepository.update(it.hold(null, timeProvider.now())) }
        holdRepository.delete(existing)
    }

    @Transactional
    open fun complete(event: Event, hold: SeatReservationHold) {
        val existing = repository.findByIdAndEventId(hold.reservation.id, event.id) ?: return
        val left = existing.amount - hold.reservation.places.size
        if (left > 0) repository.update(existing.update(SeatReservationChangeRequest(existing.name, left), timeProvider.now())) else repository.delete(existing)
    }

    private fun savePlaces(reservation: SeatReservationData, places: List<HeldPlace>) {
        val timestamp = timeProvider.now()
        places.forEach { placeRepository.save(EventPlaceData(0, reservation.eventId, it.blockId, it.seatId, reservationId = reservation.id, created = timestamp)) }
    }

    private fun validateFree(added: Int, free: Long) {
        if (added > 0 && added > free) throw InvalidRequestException("Only ${maxOf(0, free)} places are free")
    }

    private fun validate(request: SeatReservationChangeRequest) {
        if (request.name.isBlank() || !TicketService.isValidText(request.name.trim())) throw InvalidRequestException("Name is invalid")
        if (request.amount !in 0..MAX_AMOUNT) throw InvalidRequestException("Amount is invalid")
    }

    private fun convert(reservation: SeatReservationData): SeatReservation {
        return reservation.convert(convert(placeRepository.findByReservationIdOrderById(reservation.id)))
    }

    private fun convert(places: List<EventPlaceData>) = places.map { HeldPlace(it.blockId, it.seatId) }
}
