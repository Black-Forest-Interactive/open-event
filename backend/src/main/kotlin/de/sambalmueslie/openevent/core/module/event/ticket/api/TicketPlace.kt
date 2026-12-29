package de.sambalmueslie.openevent.core.module.event.ticket.api

data class TicketPlace(
    val type: TicketPlaceType,
    val blockId: Long?,
    val label: String,
) {
    fun format(): String = when (type) {
        TicketPlaceType.SEAT -> label
        TicketPlaceType.WHEELCHAIR -> "$label (Rollstuhl)"
        TicketPlaceType.STANDING -> "Stehplatz, $label"
        TicketPlaceType.FREE -> "Freie Platzwahl"
    }
}
