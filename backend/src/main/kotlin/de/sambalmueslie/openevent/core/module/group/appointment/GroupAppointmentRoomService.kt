package de.sambalmueslie.openevent.core.module.group.appointment

import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointment
import de.sambalmueslie.openevent.core.module.group.appointment.api.GroupAppointmentChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.RoomBookingCrudService
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingChangeRequest
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus
import de.sambalmueslie.openevent.core.module.site.SiteModule
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class GroupAppointmentRoomService(
    private val bookingService: RoomBookingCrudService,
    private val roomService: RoomCrudService,
    private val accountService: AccountCrudService,
    private val moduleService: ModuleService,
) {

    companion object {
        private val ACTIVE = setOf(RoomBookingStatus.REQUESTED, RoomBookingStatus.CONFIRMED)
    }

    fun get(appointment: GroupAppointment): RoomBooking? {
        return appointment.roomBookingId?.let { bookingService.get(it) }
    }

    fun getPlace(appointment: GroupAppointment): String {
        val room = get(appointment)?.takeIf { it.status in ACTIVE }?.let { roomService.get(it.roomId) }
        return listOfNotNull(room?.name, room?.label, appointment.appointment.location).filter { it.isNotBlank() }.joinToString(", ")
    }

    fun book(actor: Account, group: Group, request: GroupAppointmentChangeRequest, existing: GroupAppointment? = null): RoomBooking? {
        val current = existing?.let { get(it) }?.takeIf { it.status in ACTIVE }
        if (request.roomId == null) {
            current?.let { cancel(it) }
            return null
        }
        val (start, finish) = request.appointment.start to request.appointment.finish
        if (current?.roomId == request.roomId && current.start == start && current.finish == finish) return current
        if (!moduleService.isEnabled(SiteModule.KEY)) throw InvalidRequestException("Rooms are not available")
        val room = roomService.get(request.roomId) ?: throw InvalidRequestException("Cannot find room ${request.roomId}")
        val account = current?.takeIf { it.roomId == room.id }?.let { accountService.getById(it.accountId) } ?: actor
        return bookingService.create(account, room, group, RoomBookingChangeRequest(request.appointment.title, start, finish), current)
    }

    fun release(appointment: GroupAppointment) {
        get(appointment)?.takeIf { it.status in ACTIVE }?.let { cancel(it) }
    }

    private fun cancel(booking: RoomBooking) {
        val account = accountService.getById(booking.accountId) ?: return
        bookingService.cancel(account, booking)
    }
}
