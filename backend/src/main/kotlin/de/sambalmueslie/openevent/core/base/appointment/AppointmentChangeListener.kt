package de.sambalmueslie.openevent.core.base.appointment

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.base.appointment.api.AppointmentInvitation
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface AppointmentChangeListener : BusinessObjectChangeListener<Long, Appointment> {
    fun handleInvited(actor: Account, appointment: Appointment, accountIds: Set<Long>) {}
    fun handleMoved(actor: Account, appointment: Appointment) {}
    fun handleCanceled(actor: Account, appointment: Appointment) {}
    fun handleAsked(actor: Account, appointment: Appointment, accountIds: Set<Long>) {}
    fun handleReminded(actor: Account, appointment: Appointment, accountIds: Set<Long>) {}
    fun handleAnswered(actor: Account, appointment: Appointment, invitation: AppointmentInvitation) {}
}
