package de.sambalmueslie.openevent.core.module.eventvenue.api

import java.time.LocalDateTime

data class BookingSlot(
    val start: LocalDateTime,
    val finish: LocalDateTime,
) {
    companion object {
        fun create(start: LocalDateTime, finish: LocalDateTime, setupMinutes: Int, teardownMinutes: Int) =
            BookingSlot(start.minusMinutes(setupMinutes.toLong()), finish.plusMinutes(teardownMinutes.toLong()))
    }

    fun overlaps(other: BookingSlot) = start < other.finish && finish > other.start
}
