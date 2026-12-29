package de.sambalmueslie.openevent.core.module.eventvenue.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class SeatReservationChangeRequest(
    val name: String,
    val amount: Int,
) : BusinessObjectChangeRequest
