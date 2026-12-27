package de.sambalmueslie.openevent.core.module.site.venue.layout.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayout
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlock
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutBlockChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutChangeRequest
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.VenueLayoutSeat
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.transaction.annotation.Transactional
import jakarta.inject.Singleton
import java.time.LocalDateTime
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
open class VenueLayoutStorageService(
    private val repository: VenueLayoutRepository,
    private val blockRepository: VenueLayoutBlockRepository,
    private val seatRepository: VenueLayoutSeatRepository,
    private val converter: VenueLayoutConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, VenueLayout, VenueLayoutChangeRequest, VenueLayoutData>(repository, converter, cacheService, VenueLayout::class, logger), VenueLayoutStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(VenueLayoutStorageService::class.java)
        private const val VENUE_REFERENCE = "venue"
        private val SEAT_ORDER = compareBy<VenueLayoutSeat>({ it.rowLabel.length }, { it.rowLabel }, { it.seatNumber })
    }

    @Transactional
    override fun create(request: VenueLayoutChangeRequest, venue: Venue): VenueLayout {
        return create(request, mapOf(VENUE_REFERENCE to venue))
    }

    @Transactional
    override fun update(id: Long, request: VenueLayoutChangeRequest): VenueLayout {
        return super.update(id, request)
    }

    override fun createData(request: VenueLayoutChangeRequest, properties: Map<String, Any>): VenueLayoutData {
        val venue = properties[VENUE_REFERENCE] as? Venue ?: throw InvalidRequestException("Cannot find venue")
        return VenueLayoutData.create(venue, request, timeProvider.now())
    }

    override fun updateData(data: VenueLayoutData, request: VenueLayoutChangeRequest): VenueLayoutData {
        return data.update(request, timeProvider.now())
    }

    override fun createDependencies(request: VenueLayoutChangeRequest, properties: Map<String, Any>, result: VenueLayout) {
        saveBlocks(result, request.blocks)
    }

    override fun updateDependencies(request: VenueLayoutChangeRequest, result: VenueLayout) {
        saveBlocks(result, request.blocks)
    }

    override fun get(venue: Venue): List<VenueLayout> {
        return repository.findByVenueId(venue.id).let { converter.convert(it) }
    }

    override fun getBlocks(layout: VenueLayout): List<VenueLayoutBlock> {
        val blocks = blockRepository.findByLayoutIdOrderBySortOrder(layout.id)
        val seats = getSeats(blocks).groupBy { it.blockId }
        return blocks.map { block -> block.convert(seats[block.id].orEmpty().map { it.convert() }.sortedWith(SEAT_ORDER)) }
    }

    @Transactional
    override fun setDefault(layout: VenueLayout): VenueLayout {
        repository.findByVenueId(layout.venueId)
            .filter { it.defaultLayout && it.id != layout.id }
            .forEach { patchData(it) { data -> data.defaultLayout = false } }
        return patchData(layout.id) { it.defaultLayout = true } ?: throw InvalidRequestException("Cannot find layout ${layout.id}")
    }

    private fun saveBlocks(layout: VenueLayout, requests: List<VenueLayoutBlockChangeRequest>) {
        val timestamp = timeProvider.now()
        val blocks = blockRepository.findByLayoutIdOrderBySortOrder(layout.id).associateBy { it.id }
        val seats = getSeats(blocks.values).associateBy { it.id }

        val removedSeats = seats.keys - requests.flatMap { it.seats }.mapNotNull { it.id }.toSet()
        if (removedSeats.isNotEmpty()) seatRepository.deleteByIdIn(removedSeats)

        val newSeats = mutableListOf<VenueLayoutSeatData>()
        val changedSeats = mutableListOf<VenueLayoutSeatData>()
        requests.forEachIndexed { index, request ->
            val blockId = saveBlock(layout, index, request, blocks[request.id], timestamp).id
            request.seats.forEach { seat ->
                val existing = seats[seat.id]
                when {
                    existing == null -> newSeats.add(VenueLayoutSeatData.create(blockId, seat, timestamp))
                    !existing.matches(blockId, seat) -> changedSeats.add(existing.update(blockId, seat, timestamp))
                }
            }
        }
        if (changedSeats.isNotEmpty()) seatRepository.updateAll(changedSeats)
        if (newSeats.isNotEmpty()) seatRepository.saveAll(newSeats)

        val removedBlocks = blocks.keys - requests.mapNotNull { it.id }.toSet()
        if (removedBlocks.isNotEmpty()) blockRepository.deleteByIdIn(removedBlocks)
    }

    private fun saveBlock(layout: VenueLayout, index: Int, request: VenueLayoutBlockChangeRequest, existing: VenueLayoutBlockData?, timestamp: LocalDateTime): VenueLayoutBlockData {
        if (existing == null) return blockRepository.save(VenueLayoutBlockData.create(layout.id, index, request, timestamp))
        return blockRepository.update(existing.update(index, request, timestamp))
    }

    private fun getSeats(blocks: Collection<VenueLayoutBlockData>): List<VenueLayoutSeatData> {
        if (blocks.isEmpty()) return emptyList()
        return seatRepository.findByBlockIdIn(blocks.map { it.id }.toSet())
    }
}
