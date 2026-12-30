package de.sambalmueslie.openevent.core.module.kids.api

import java.time.LocalTime

data class KidsServiceChangeRequest(
    val start: LocalTime,
    val finish: LocalTime,
    val needed: Int?,
)
