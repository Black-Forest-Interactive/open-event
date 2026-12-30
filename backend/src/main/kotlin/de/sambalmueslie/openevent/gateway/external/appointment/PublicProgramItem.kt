package de.sambalmueslie.openevent.gateway.external.appointment

import de.sambalmueslie.openevent.core.base.reference.api.Reference
import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlanEntry
import java.time.LocalTime

data class PublicProgramItem(
    val id: Long,
    val title: String,
    val time: LocalTime,
    val preparation: Boolean,
    val song: Boolean,
    val minutes: Int?,
    val key: String?,
    val who: String,
    val note: String,
    val technique: String,
    val author: String?,
    val meter: String?,
    val tempo: Int?,
    val references: List<Reference>,
) {
    companion object {
        fun create(entry: WorshipPlanEntry, references: List<Reference>): PublicProgramItem {
            val item = entry.item
            val song = entry.song
            return PublicProgramItem(
                item.id, entry.title, entry.time, item.start != null, song != null, item.minutes, item.key ?: song?.key, entry.who, item.note, item.technique, song?.author, song?.meter, song?.tempo, references
            )
        }
    }
}
