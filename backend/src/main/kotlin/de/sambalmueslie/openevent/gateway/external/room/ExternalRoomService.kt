package de.sambalmueslie.openevent.gateway.external.room

import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingRuleService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.group.booking.approval.RoomBookingApproval
import de.sambalmueslie.openevent.core.module.group.booking.approval.RoomBookingApprovalService
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingOccurrence
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import jakarta.inject.Singleton

@Singleton
class ExternalRoomService(
    private val approvalService: RoomBookingApprovalService,
    private val bookingService: RoomBookingCrudService,
    private val ruleService: RoomBookingRuleService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {
    companion object {
        private val STATUS_ORDER = listOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED, RoomBookingStatus.REJECTED, RoomBookingStatus.EXPIRED, RoomBookingStatus.CANCELED)
    }

    private val logger = audit.getLogger("EXTERNAL Room API")

    fun get(token: String): PublicRoomRequest? = approvalService.get(token)?.let { getInfo(it) }

    fun confirm(token: String): PublicRoomRequest? =
        decide(token, AuditAction.ROOM_BOOKING_CONFIRMED, AuditAction.ROOM_BOOKING_SERIES_CONFIRMED) { approvalService.confirm(it) }

    fun reject(token: String, reason: String): PublicRoomRequest? =
        decide(token, AuditAction.ROOM_BOOKING_REJECTED, AuditAction.ROOM_BOOKING_SERIES_REJECTED) { approvalService.reject(it, reason) }

    private fun decide(token: String, single: AuditAction, series: AuditAction, action: (RoomBookingApproval) -> List<RoomBooking>): PublicRoomRequest? {
        val approval = approvalService.get(token) ?: return null
        val booking = approval.bookings.first()
        val result = action(approval)
        val actor = accountService.getInfo(approval.account)
        logger.trace(actor.email.ifBlank { actor.name }, if (booking.seriesId == null) single else series, (booking.seriesId ?: booking.id).toString(), result)
        return get(token)
    }

    private fun getInfo(approval: RoomBookingApproval): PublicRoomRequest? {
        val bookings = approval.bookings
        val first = bookings.first()
        val group = groupService.get(first.groupId) ?: return null
        val requestedBy = accountService.get(first.accountId)?.let { accountService.getInfo(it).getTitle() }.orEmpty()
        val status = STATUS_ORDER.first { status -> bookings.any { it.status == status } }
        val reason = bookings.firstOrNull { it.status == status }?.reason.orEmpty()
        val occurrences = bookings.map { RoomBookingOccurrence(it.start, it.finish, isAvailable(it)) }
        return PublicRoomRequest(approval.room.name, approval.site.name, group.title, requestedBy, first.title, status, reason, ruleService.getExpires(first), occurrences)
    }

    private fun isAvailable(booking: RoomBooking) = when (booking.status) {
        RoomBookingStatus.REQUESTED -> bookingService.isAvailable(booking)
        else -> booking.status == RoomBookingStatus.CONFIRMED
    }
}
