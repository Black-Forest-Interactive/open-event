package de.sambalmueslie.openevent.gateway.portal.worship

import de.sambalmueslie.openevent.core.module.worship.service.api.WorshipPlanEntry
import java.time.LocalTime

data class WorshipItemInfo(
    val id: Long,
    val title: String,
    val time: LocalTime,
    val preparation: Boolean,
    val minutes: Int?,
    val key: String?,
    val personId: Long?,
    val who: String,
    val ownWho: String,
    val note: String,
    val technique: String,
    val song: WorshipSongInfo?,
) {
    companion object {
        fun create(entry: WorshipPlanEntry, song: WorshipSongInfo?): WorshipItemInfo {
            val item = entry.item
            return WorshipItemInfo(item.id, entry.title, entry.time, item.start != null, item.minutes, item.key ?: song?.key, item.personId, entry.who, item.who, item.note, item.technique, song)
        }
    }
}
