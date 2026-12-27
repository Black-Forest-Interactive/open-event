package de.sambalmueslie.openevent.core.module.group.booking

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.module.group.booking.api.RoomBooking
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface RoomBookingChangeListener : BusinessObjectChangeListener<Long, RoomBooking> {
    fun handleConfirmed(actor: Account, booking: RoomBooking) {}
    fun handleRejected(actor: Account, booking: RoomBooking) {}
    fun handleExpired(actor: Account, booking: RoomBooking) {}
    fun handleCanceled(actor: Account, booking: RoomBooking) {}
}
