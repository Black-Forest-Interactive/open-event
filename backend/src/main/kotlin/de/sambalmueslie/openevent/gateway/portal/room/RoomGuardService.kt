package de.sambalmueslie.openevent.gateway.portal.room

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.api.RoomAccess
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingOccurrence
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeriesChangeRequest
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton
import java.time.LocalDate

@Singleton
class RoomGuardService(
    private val roomService: RoomCrudService,
    private val accessService: RoomAccessService,
    private val bookingService: RoomBookingCrudService,
    private val seriesService: RoomBookingSeriesCrudService,
    private val infoService: RoomBookingInfoService,
    private val requestService: RoomRequestInfoService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private val OCCUPANCY = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
        private val OWN = OCCUPANCY + RoomBookingStatus.REJECTED + RoomBookingStatus.EXPIRED
    }

    private val logger = audit.getLogger("APP Room API")

    fun getAll(auth: Authentication): List<RoomInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        return accessService.getAccess(account).map { RoomInfo.create(it) }
    }

    fun get(auth: Authentication, id: Long): RoomInfo? = withAccess(auth, id) { _, access -> RoomInfo.create(access) }

    fun getBookings(auth: Authentication, id: Long, from: LocalDate, to: LocalDate): List<RoomBookingInfo>? =
        withAccess(auth, id) { account, access ->
            if (to.isBefore(from)) throw InvalidRequestException("End must not be before start")
            val bookings = bookingService.get(access.room, from.atStartOfDay(), to.plusDays(1).atStartOfDay())
            infoService.getInfo(account, bookings.filter { it.status in OCCUPANCY })
        }

    fun getOwnBookings(auth: Authentication): List<RoomBookingInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        return infoService.getInfo(account, bookingService.getUpcoming(account).filter { it.status in OWN })
    }

    fun getRequests(auth: Authentication): List<RoomRequestInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        return requestService.getRequests(account)
    }

    fun createBooking(auth: Authentication, id: Long, groupId: Long, request: RoomBookingChangeRequest): RoomBookingInfo? =
        withAccess(auth, id) { account, access ->
            val group = groupService.get(groupId) ?: return@withAccess null
            val booking = logger.traceCreate(auth, request) { bookingService.create(account, access.room, group, request) }
            infoService.getInfo(account, listOf(booking)).firstOrNull()
        }

    fun confirmBooking(auth: Authentication, bookingId: Long): RoomBookingInfo? =
        changeBooking(auth, bookingId, AuditAction.ROOM_BOOKING_CONFIRMED) { account, booking -> bookingService.confirm(account, booking) }

    fun rejectBooking(auth: Authentication, bookingId: Long, reason: String): RoomBookingInfo? =
        changeBooking(auth, bookingId, AuditAction.ROOM_BOOKING_REJECTED) { account, booking -> bookingService.reject(account, booking, reason) }

    fun cancelBooking(auth: Authentication, bookingId: Long): RoomBookingInfo? =
        changeBooking(auth, bookingId, AuditAction.ROOM_BOOKING_CANCELED) { account, booking -> bookingService.cancel(account, booking) }

    fun previewSeries(auth: Authentication, id: Long, request: RoomBookingSeriesChangeRequest): List<RoomBookingOccurrence>? =
        withAccess(auth, id) { _, access -> seriesService.preview(access.room, request) }

    fun createSeries(auth: Authentication, id: Long, groupId: Long, request: RoomBookingSeriesChangeRequest): List<RoomBookingInfo>? =
        withAccess(auth, id) { account, access ->
            val group = groupService.get(groupId) ?: return@withAccess null
            val series = logger.traceCreate(auth, request) { seriesService.create(account, access.room, group, request) }
            infoService.getInfo(account, seriesService.getBookings(series))
        }

    fun confirmSeries(auth: Authentication, seriesId: Long): List<RoomBookingInfo>? =
        changeSeries(auth, seriesId, AuditAction.ROOM_BOOKING_SERIES_CONFIRMED) { account, series -> seriesService.confirm(account, series) }

    fun rejectSeries(auth: Authentication, seriesId: Long, reason: String): List<RoomBookingInfo>? =
        changeSeries(auth, seriesId, AuditAction.ROOM_BOOKING_SERIES_REJECTED) { account, series -> seriesService.reject(account, series, reason) }

    fun cancelSeries(auth: Authentication, seriesId: Long): List<RoomBookingInfo>? =
        changeSeries(auth, seriesId, AuditAction.ROOM_BOOKING_SERIES_CANCELED) { account, series -> seriesService.cancel(account, series) }

    private fun changeBooking(auth: Authentication, bookingId: Long, action: AuditAction, change: (Account, RoomBooking) -> RoomBooking): RoomBookingInfo? {
        val account = accountService.get(auth) ?: return null
        val booking = bookingService.get(bookingId) ?: return null
        val result = logger.traceAction(auth, action, bookingId.toString()) { change(account, booking) } ?: return null
        return infoService.getInfo(account, listOf(result)).firstOrNull()
    }

    private fun changeSeries(auth: Authentication, seriesId: Long, action: AuditAction, change: (Account, RoomBookingSeries) -> List<RoomBooking>): List<RoomBookingInfo>? {
        val account = accountService.get(auth) ?: return null
        val series = seriesService.get(seriesId) ?: return null
        val result = logger.traceAction(auth, action, seriesId.toString()) { change(account, series) } ?: return null
        return infoService.getInfo(account, result)
    }

    private fun <T : Any> withAccess(auth: Authentication, id: Long, action: (Account, RoomAccess) -> T?): T? {
        val account = accountService.get(auth) ?: return null
        val room = roomService.get(id) ?: return null
        val access = accessService.getAccess(room, account) ?: return null
        return action(account, access)
    }
}
