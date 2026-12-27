package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingRuleService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingOccurrence
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class RoomRequestInfoService(
    private val accessService: RoomAccessService,
    private val bookingService: RoomBookingCrudService,
    private val ruleService: RoomBookingRuleService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
) {

    fun getRequests(account: Account): List<RoomRequestInfo> {
        val managed = accessService.getAccess(account).filter { it.canManage }.associateBy { it.room.id }
        val bookings = bookingService.getRequested(managed.values.map { it.room })
        val groups = groupService.getByIds(bookings.map { it.groupId }.toSet()).associateBy { it.id }
        val names = accountService.getByIds(bookings.map { it.accountId }.toSet()).associate { it.id to accountService.getInfo(it).getTitle() }
        return bookings.groupBy { Pair(it.seriesId, if (it.seriesId == null) it.id else null) }.values.mapNotNull { requested ->
            val first = requested.first()
            val access = managed[first.roomId] ?: return@mapNotNull null
            val group = groups[first.groupId] ?: return@mapNotNull null
            RoomRequestInfo(
                first.id, first.seriesId, access.room.id, access.room.name, access.site.name, RoomGroupInfo(group.id, group.title),
                names[first.accountId].orEmpty(), first.title, first.created, ruleService.getExpires(first),
                requested.map { RoomBookingOccurrence(it.start, it.finish, bookingService.isAvailable(it)) }
            )
        }.sortedWith(compareBy({ it.created }, { it.bookingId }))
    }
}
