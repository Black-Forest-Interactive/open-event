package de.sambalmueslie.openevent.core.module.eventvenue

import de.sambalmueslie.openevent.core.module.eventvenue.api.HeldPlace
import de.sambalmueslie.openevent.core.module.eventvenue.api.StandingHoldRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlock
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockType
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeat
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeatType
import de.sambalmueslie.openevent.error.InvalidRequestException

object SeatFinder {

    private val BOOKABLE = setOf(VenueLayoutSeatType.BOOKABLE, VenueLayoutSeatType.WHEELCHAIR)

    fun isBookable(seat: VenueLayoutSeat) = seat.type in BOOKABLE

    fun getSeatCapacity(blocks: List<VenueLayoutBlock>) = blocks.sumOf { block -> block.seats.count { isBookable(it) } }

    fun getStandingCapacity(block: VenueLayoutBlock) = if (block.type == VenueLayoutBlockType.STANDING) block.capacity ?: 0 else 0

    fun find(blocks: List<VenueLayoutBlock>, occupied: Set<Long>, standing: Map<Long, Int>, amount: Int): List<HeldPlace> {
        val free = blocks.flatMap { block -> block.seats.filter { it.id !in occupied }.map { block.id to it } }
        val seats = free.filter { (_, seat) -> seat.type == VenueLayoutSeatType.BOOKABLE }
        val adjacent = seats.groupBy { (blockId, seat) -> blockId to seat.rowLabel }.values.firstNotNullOfOrNull { findAdjacent(it, amount) }
        if (adjacent != null) return adjacent.map { it.toPlace() }

        val upright = blocks.flatMap { block -> List(maxOf(0, getStandingCapacity(block) - (standing[block.id] ?: 0))) { HeldPlace(block.id, null) } }
        val wheelchair = free.filter { (_, seat) -> seat.type == VenueLayoutSeatType.WHEELCHAIR }
        return (seats.map { it.toPlace() } + upright + wheelchair.map { it.toPlace() }).take(amount)
    }

    fun findGroup(blocks: List<VenueLayoutBlock>, occupied: Set<Long>, amount: Int): List<HeldPlace> {
        val runs = blocks.flatMap { block -> block.seats.groupBy { it.rowLabel }.values.flatMap { getRuns(block.id, it, occupied) } }
        val fitting = runs.find { it.size >= amount } ?: return runs.sortedByDescending { it.size }.flatten().take(amount)
        val offset = (fitting.size - amount) / 2
        return fitting.subList(offset, offset + amount)
    }

    fun validate(blocks: List<VenueLayoutBlock>, seatIds: List<Long>, standing: List<StandingHoldRequest>, range: IntRange) {
        val blockIds = standing.map { it.blockId }.toSet()
        val bookable = blocks.flatMap { it.seats }.filter { isBookable(it) }.map { it.id }.toSet()
        val standingBlocks = blocks.filter { it.type == VenueLayoutBlockType.STANDING }.map { it.id }.toSet()
        if (seatIds.toSet().size != seatIds.size || !bookable.containsAll(seatIds)) throw InvalidRequestException("Seats cannot be selected")
        if (blockIds.size != standing.size || !standingBlocks.containsAll(blockIds)) throw InvalidRequestException("Standing blocks cannot be selected")
        if (standing.any { it.amount !in 1..range.last }) throw InvalidRequestException("Amount of standing places is invalid")
        if (seatIds.size + standing.sumOf { it.amount.toLong() } !in range.first.toLong()..range.last.toLong()) {
            throw InvalidRequestException("Between ${range.first} and ${range.last} places can be selected")
        }
    }

    private fun getRuns(blockId: Long, row: List<VenueLayoutSeat>, occupied: Set<Long>): List<List<HeldPlace>> {
        return row.filter { it.type == VenueLayoutSeatType.BOOKABLE && it.id !in occupied }
            .sortedBy { it.seatNumber }
            .withIndex()
            .groupBy { (index, seat) -> seat.seatNumber - index }
            .values.map { run -> run.map { HeldPlace(blockId, it.value.id) } }
    }

    private fun findAdjacent(row: List<Pair<Long, VenueLayoutSeat>>, amount: Int): List<Pair<Long, VenueLayoutSeat>>? {
        return row.sortedBy { it.second.seatNumber }.windowed(amount).find { it.last().second.seatNumber - it.first().second.seatNumber == amount - 1 }
    }

    private fun Pair<Long, VenueLayoutSeat>.toPlace() = HeldPlace(first, second.id)
}
