package de.sambalmueslie.openevent.core.module.site.room

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.module.site.api.Site
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.module.site.room.api.RoomChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.db.RoomStorage
import de.sambalmueslie.openevent.core.module.site.venue.VenueCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class RoomCrudService(
    private val storage: RoomStorage,
    private val venueService: VenueCrudService,
) : BaseCrudService<Long, Room, RoomChangeRequest, RoomChangeListener>(storage) {

    companion object {
        private const val MAX_LENGTH = 255
        private val ORDER = compareBy<Room, Int?>(nullsLast()) { it.floor }.thenBy { it.name.lowercase() }.thenBy { it.id }
    }

    fun get(site: Site): List<Room> {
        return storage.get(site).sortedWith(ORDER)
    }

    fun create(actor: Account, site: Site, request: RoomChangeRequest): Room {
        isValid(request)
        val result = storage.create(request, site)
        notifyCreated(actor, result)
        return result
    }

    override fun delete(actor: Account, id: Long): Room? {
        val room = storage.get(id) ?: return null
        venueService.deleteByRoom(actor, room)
        return super.delete(actor, id)
    }

    fun deleteBySite(actor: Account, site: Site) {
        storage.get(site).forEach { delete(actor, it.id) }
    }

    override fun isValid(request: RoomChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.name.length > MAX_LENGTH) throw InvalidRequestException("Name is too long")
        if (request.label.length > MAX_LENGTH) throw InvalidRequestException("Label is too long")
        if (request.capacity != null && request.capacity < 0) throw InvalidRequestException("Capacity must not be negative")
    }
}
