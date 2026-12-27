package de.sambalmueslie.openevent.core.module.event.registration.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class RegistrationChangeRequest(
    val maxGuestAmount: Int,
    val interestedAllowed: Boolean,
    val ticketsEnabled: Boolean
) : BusinessObjectChangeRequest
