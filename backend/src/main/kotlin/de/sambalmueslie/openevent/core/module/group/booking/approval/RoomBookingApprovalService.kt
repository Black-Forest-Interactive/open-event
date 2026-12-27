package de.sambalmueslie.openevent.core.module.group.booking.approval

import de.sambalmueslie.openevent.core.module.group.RoomAccessService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.approval.db.RoomBookingApprovalData
import de.sambalmueslie.openevent.core.module.group.booking.approval.db.RoomBookingApprovalRepository
import de.sambalmueslie.openevent.core.module.group.booking.series.RoomBookingSeriesCrudService
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton
import java.security.SecureRandom
import java.util.Base64

@Singleton
class RoomBookingApprovalService(
    private val repository: RoomBookingApprovalRepository,
    private val bookingService: RoomBookingCrudService,
    private val seriesService: RoomBookingSeriesCrudService,
    private val accessService: RoomAccessService,
    private val roomService: RoomCrudService,
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
    private val timeProvider: TimeProvider,
) {

    companion object {
        private const val TOKEN_BYTES = 32
        private val random = SecureRandom()
        private val encoder = Base64.getUrlEncoder().withoutPadding()
    }

    fun createLink(booking: RoomBooking, manager: Account): String {
        val token = encoder.encodeToString(ByteArray(TOKEN_BYTES).also { random.nextBytes(it) })
        repository.save(RoomBookingApprovalData(0, token, booking.id, manager.id, timeProvider.now()))
        return UriBuilder.of(settingsService.getShareUrl()).path("room").path(token).toString()
    }

    fun get(token: String): RoomBookingApproval? {
        val data = repository.findByToken(token) ?: return null
        val account = accountService.get(data.accountId) ?: return null
        val booking = bookingService.get(data.bookingId) ?: return null
        val room = roomService.get(booking.roomId) ?: return null
        val access = accessService.getAccess(room, account)?.takeIf { it.canManage } ?: return null
        return RoomBookingApproval(account, access.site, room, getBookings(booking))
    }

    fun confirm(approval: RoomBookingApproval): List<RoomBooking> {
        val booking = approval.bookings.first()
        val series = booking.seriesId?.let { seriesService.get(it) } ?: return listOf(bookingService.confirm(approval.account, booking))
        return seriesService.confirm(approval.account, series)
    }

    fun reject(approval: RoomBookingApproval, reason: String): List<RoomBooking> {
        val booking = approval.bookings.first()
        val series = booking.seriesId?.let { seriesService.get(it) } ?: return listOf(bookingService.reject(approval.account, booking, reason))
        return seriesService.reject(approval.account, series, reason)
    }

    private fun getBookings(booking: RoomBooking): List<RoomBooking> {
        val series = booking.seriesId?.let { seriesService.get(it) } ?: return listOf(booking)
        val bookings = seriesService.getBookings(series)
        return bookings.filter { it.status != RoomBookingStatus.CANCELED }.ifEmpty { bookings }
    }
}
