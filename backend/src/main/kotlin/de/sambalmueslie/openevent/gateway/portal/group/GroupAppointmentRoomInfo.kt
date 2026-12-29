package de.sambalmueslie.openevent.gateway.portal.group

import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBookingStatus

data class GroupAppointmentRoomInfo(
    val id: Long,
    val name: String,
    val label: String,
    val bookingId: Long,
    val status: RoomBookingStatus,
)
