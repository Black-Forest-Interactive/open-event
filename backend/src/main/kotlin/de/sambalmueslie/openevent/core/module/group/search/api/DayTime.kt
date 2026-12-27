package de.sambalmueslie.openevent.core.module.group.search.api

enum class DayTime(val fromHour: Int, val toHour: Int) {
    MORNING(0, 12),
    AFTERNOON(12, 17),
    EVENING(17, 24)
}
