package de.sambalmueslie.openevent.core.module.site.venue.layout

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.module.site.venue.api.Venue
import de.sambalmueslie.openevent.core.module.site.venue.layout.api.*
import de.sambalmueslie.openevent.core.module.site.venue.layout.db.VenueLayoutStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class VenueLayoutCrudService(
    private val storage: VenueLayoutStorage,
) : BaseCrudService<Long, VenueLayout, VenueLayoutChangeRequest, VenueLayoutChangeListener>(storage) {

    companion object {
        private const val MAX_LENGTH = 255
        private val OPACITY = 0..100
        private val ROTATION = 0..359
        private val STAGE_SIZE = 1..5000
    }

    fun get(venue: Venue): List<VenueLayout> {
        return storage.get(venue).sortedWith(compareBy({ it.name.lowercase() }, { it.id }))
    }

    fun getPlan(layout: VenueLayout): VenueLayoutPlan {
        return VenueLayoutPlan(layout, storage.getBlocks(layout))
    }

    fun create(actor: Account, venue: Venue, request: VenueLayoutChangeRequest): VenueLayout {
        isValid(request)
        validateIds(request, emptyList())
        val result = storage.create(request, venue)
        notifyCreated(actor, result)
        return result
    }

    override fun update(actor: Account, id: Long, request: VenueLayoutChangeRequest): VenueLayout {
        val layout = storage.get(id) ?: throw InvalidRequestException("Cannot find layout $id")
        validateIds(request, storage.getBlocks(layout))
        return super.update(actor, id, request)
    }

    fun copy(actor: Account, venue: Venue, layout: VenueLayout, request: VenueLayoutCopyRequest): VenueLayout {
        val blocks = storage.getBlocks(layout).map { block ->
            val seats = block.seats.map { VenueLayoutSeatChangeRequest(null, it.rowLabel, it.seatNumber, it.type, it.posX, it.posY) }
            VenueLayoutBlockChangeRequest(null, block.type, block.name, block.capacity, block.accessible, block.posX, block.posY, block.rotation, seats, block.width, block.height)
        }
        return create(actor, venue, VenueLayoutChangeRequest(request.name, layout.floorUrl, layout.floorOpacity, layout.floorScale, layout.floorX, layout.floorY, blocks))
    }

    fun setDefault(actor: Account, layout: VenueLayout): VenueLayout {
        val result = storage.setDefault(layout)
        notifyUpdated(actor, result)
        return result
    }

    fun deleteByVenue(actor: Account, venue: Venue) {
        storage.get(venue).forEach { delete(actor, it.id) }
    }

    override fun isValid(request: VenueLayoutChangeRequest) {
        validateName(request.name)
        if (request.floorUrl.length > MAX_LENGTH) throw InvalidRequestException("Floor url is too long")
        if (request.floorOpacity != null && request.floorOpacity !in OPACITY) throw InvalidRequestException("Floor opacity must be between 0 and 100")
        if (request.floorScale != null && request.floorScale <= 0) throw InvalidRequestException("Floor scale must be positive")
        request.blocks.forEach { validateBlock(it) }
    }

    private fun validateBlock(block: VenueLayoutBlockChangeRequest) {
        validateName(block.name)
        if (block.rotation !in ROTATION) throw InvalidRequestException("Rotation must be between 0 and 359")
        if (block.type != VenueLayoutBlockType.STAGE && (block.width != null || block.height != null)) throw InvalidRequestException("Only a stage has a size")
        when (block.type) {
            VenueLayoutBlockType.STANDING -> {
                if (block.capacity == null || block.capacity < 0) throw InvalidRequestException("Standing block needs a capacity")
                if (block.seats.isNotEmpty()) throw InvalidRequestException("Standing block cannot have seats")
            }

            VenueLayoutBlockType.SEATED -> {
                if (block.capacity != null) throw InvalidRequestException("Capacity of a seated block results from its seats")
            }

            VenueLayoutBlockType.STAGE -> {
                if (listOf(block.width, block.height).any { it == null || it !in STAGE_SIZE }) throw InvalidRequestException("Stage needs a width and height between ${STAGE_SIZE.first} and ${STAGE_SIZE.last}")
                if (block.capacity != null || block.seats.isNotEmpty()) throw InvalidRequestException("Stage cannot have places")
            }
        }
        block.seats.forEach {
            validateName(it.rowLabel)
            if (it.seatNumber < 1) throw InvalidRequestException("Seat number must be positive")
        }
        val positions = block.seats.map { it.rowLabel to it.seatNumber }
        if (positions.size != positions.toSet().size) throw InvalidRequestException("Seats of a block must be unique")
    }

    private fun validateName(name: String) {
        if (name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (name.length > MAX_LENGTH) throw InvalidRequestException("Name is too long")
    }

    private fun validateIds(request: VenueLayoutChangeRequest, existing: List<VenueLayoutBlock>) {
        validateIds(request.blocks.mapNotNull { it.id }, existing.map { it.id }.toSet())
        validateIds(request.blocks.flatMap { it.seats }.mapNotNull { it.id }, existing.flatMap { it.seats }.map { it.id }.toSet())
    }

    private fun validateIds(ids: List<Long>, existing: Set<Long>) {
        if (ids.size != ids.toSet().size) throw InvalidRequestException("Ids must be unique")
        val unknown = ids - existing
        if (unknown.isNotEmpty()) throw InvalidRequestException("Ids $unknown do not belong to the layout")
    }
}
