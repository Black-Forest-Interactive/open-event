package de.sambalmueslie.openevent.core.module.group.booking

import de.sambalmueslie.openevent.core.module.group.GroupChangeListener
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.db.RoomBookingStorage
import de.sambalmueslie.openevent.core.module.group.booking.series.db.RoomBookingSeriesStorage
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.room.RoomChangeListener
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.site.room.api.Room
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.error.InvalidRequestException
import io.micronaut.transaction.TransactionOperations
import jakarta.inject.Singleton
import java.sql.Connection
import java.time.LocalDateTime

@Singleton
class RoomBookingRuleService(
    private val bookingStorage: RoomBookingStorage,
    private val seriesStorage: RoomBookingSeriesStorage,
    private val accessService: RoomAccessService,
    private val siteService: SiteCrudService,
    private val roomService: RoomCrudService,
    private val transactions: TransactionOperations<Connection>,
    groupService: GroupCrudService,
) {

    companion object {
        private const val MAX_LENGTH = 255
        const val EXPIRATION_DAYS = 3L
    }

    init {
        groupService.register(object : GroupChangeListener {
            override fun handleDeleted(actor: Account, obj: Group) = resetCache()
        })
        roomService.register(object : RoomChangeListener {
            override fun handleDeleted(actor: Account, obj: Room) = resetCache()
        })
    }

    fun checkBookable(actor: Account, room: Room, group: Group) {
        if (accessService.getBookableGroups(room, actor).none { it.id == group.id }) {
            throw IllegalAccessException("Account ${actor.id} cannot book room ${room.id} for group ${group.id}")
        }
    }

    fun checkManager(actor: Account, roomId: Long) {
        val site = roomService.get(roomId)?.let { siteService.get(it.siteId) }
        if (site == null || !siteService.hasRole(site, actor, SiteRole.ROOM_MANAGE)) {
            throw IllegalAccessException("Account ${actor.id} cannot manage bookings of room $roomId")
        }
    }

    fun getExpires(booking: RoomBooking): LocalDateTime {
        val expires = booking.created.plusDays(EXPIRATION_DAYS)
        return if (booking.seriesId == null) minOf(expires, booking.start) else expires
    }

    fun checkReason(reason: String) {
        if (reason.isBlank()) throw InvalidRequestException("Reason cannot be blank")
        if (reason.length > MAX_LENGTH) throw InvalidRequestException("Reason is too long")
    }

    fun <T : Any> withLock(roomId: Long, action: () -> T): T {
        try {
            return transactions.executeWrite {
                bookingStorage.lock(roomId)
                action()
            }
        } catch (e: Exception) {
            resetCache()
            throw e
        }
    }

    private fun resetCache() {
        bookingStorage.resetCache()
        seriesStorage.resetCache()
    }
}
