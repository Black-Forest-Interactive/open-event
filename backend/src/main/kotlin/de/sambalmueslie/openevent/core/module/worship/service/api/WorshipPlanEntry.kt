package de.sambalmueslie.openevent.core.module.worship.service.api

import de.sambalmueslie.openevent.core.module.worship.song.api.Song
import de.sambalmueslie.openevent.core.module.worship.song.program.api.ProgramItem
import java.time.LocalTime

data class WorshipPlanEntry(
    val item: ProgramItem,
    val song: Song?,
    val time: LocalTime,
    val who: String,
) {
    val title: String get() = song?.title ?: item.title
}
