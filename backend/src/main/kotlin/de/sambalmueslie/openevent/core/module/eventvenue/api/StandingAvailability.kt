package de.sambalmueslie.openevent.core.module.eventvenue.api

data class StandingAvailability(
    val blockId: Long,
    val capacity: Int,
    val free: Int,
)
