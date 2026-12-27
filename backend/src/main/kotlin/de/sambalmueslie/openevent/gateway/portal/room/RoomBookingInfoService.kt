package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.site.SiteCrudService
import de.sambalmueslie.openevent.core.module.site.api.SiteRole
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton

@Singleton
class RoomBookingInfoService(
    private val roomService: RoomCrudService,
    private val siteService: SiteCrudService,
    private val groupService: GroupCrudService,
    private val timeProvider: TimeProvider,
) {
    companion object {
        private val CANCELABLE = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
    }

    fun getInfo(account: Account, bookings: List<RoomBooking>): List<RoomBookingInfo> {
        val rooms = roomService.getByIds(bookings.map { it.roomId }.toSet()).associateBy { it.id }
        val sites = siteService.getByIds(rooms.values.map { it.siteId }.toSet()).associateBy { it.id }
        val groups = groupService.getByIds(bookings.map { it.groupId }.toSet()).associateBy { it.id }
        val managed = sites.values.filter { siteService.hasRole(it, account, SiteRole.ROOM_MANAGE) }.map { it.id }.toSet()
        val now = timeProvider.now()
        return bookings.mapNotNull { booking ->
            val room = rooms[booking.roomId] ?: return@mapNotNull null
            val site = sites[room.siteId] ?: return@mapNotNull null
            val group = groups[booking.groupId] ?: return@mapNotNull null
            val canCancel = booking.status in CANCELABLE && booking.start.isAfter(now) && (booking.accountId == account.id || site.id in managed)
            RoomBookingInfo(
                booking.id, room.id, room.name, site.name, RoomGroupInfo(group.id, group.title), booking.seriesId,
                booking.title, booking.start, booking.finish, booking.status, booking.reason, canCancel
            )
        }
    }
}
