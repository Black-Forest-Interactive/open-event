package de.sambalmueslie.openevent.core.module.eventvenue.api

import de.sambalmueslie.openevent.common.BusinessObject

data class SeatReservation(
    override val id: Long,
    val name: String,
    val amount: Int,
    val places: List<HeldPlace>,
) : BusinessObject<Long>
