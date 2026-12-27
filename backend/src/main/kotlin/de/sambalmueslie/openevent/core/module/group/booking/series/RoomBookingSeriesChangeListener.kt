package de.sambalmueslie.openevent.core.module.group.booking.series

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.module.group.booking.series.api.RoomBookingSeries
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface RoomBookingSeriesChangeListener : BusinessObjectChangeListener<Long, RoomBookingSeries> {
    fun handleConfirmed(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) {}
    fun handleRejected(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) {}
    fun handleExpired(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) {}
    fun handleCanceled(actor: Account, series: RoomBookingSeries, bookings: List<RoomBooking>) {}
}
