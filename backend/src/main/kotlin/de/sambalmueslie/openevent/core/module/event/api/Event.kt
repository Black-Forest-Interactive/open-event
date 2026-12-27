package de.sambalmueslie.openevent.core.module.event.api

import de.sambalmueslie.openevent.common.BusinessObject
import de.sambalmueslie.openevent.core.formatRange
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import java.time.LocalDateTime

data class Event(
    override val id: Long,

    val owner: AccountInfo,

    val start: LocalDateTime,
    val finish: LocalDateTime,

    val title: String,
    val shortText: String,
    val longText: String,
    val imageUrl: String,
    val iconUrl: String,
    val featured: Boolean,

    val hasLocation: Boolean,
    val hasRegistration: Boolean,
    val status: EventStatus,
    val published: Boolean,

    val tags: Set<String>,

    val created: LocalDateTime,
    val changed: LocalDateTime?
) : BusinessObject<Long> {
    fun format() = formatRange(start, finish)
}
