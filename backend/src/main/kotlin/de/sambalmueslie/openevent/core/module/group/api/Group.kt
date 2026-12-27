package de.sambalmueslie.openevent.core.module.group.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Group(
    override val id: Long,
    val type: GroupType,
    val title: String,
    val shortText: String,
    val longText: String,
    val status: GroupStatus,
    val areaId: Long,
    val openForRequests: Boolean = true,
    val maxMembers: Int? = null,
) : BusinessObject<Long> {
    fun calculateFreeSeats(memberAmount: Int): Int? = maxMembers?.let { maxOf(0, it - memberAmount) }

    fun calculateAvailability(memberAmount: Int): GroupAvailability = when {
        !openForRequests -> GroupAvailability.CLOSED
        calculateFreeSeats(memberAmount) == 0 -> GroupAvailability.FULL
        else -> GroupAvailability.OPEN
    }
}
