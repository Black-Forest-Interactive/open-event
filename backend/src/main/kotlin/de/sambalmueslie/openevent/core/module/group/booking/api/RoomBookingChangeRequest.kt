package de.sambalmueslie.openevent.core.module.group.booking.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import java.time.LocalDateTime

data class RoomBookingChangeRequest(
    val title: String,
    val start: LocalDateTime,
    val finish: LocalDateTime,
) : BusinessObjectChangeRequest
