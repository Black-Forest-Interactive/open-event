package de.sambalmueslie.openevent.core.module.worship.service.api

import de.sambalmueslie.openevent.common.BusinessObject
import java.time.LocalDateTime

data class Worship(
    override val id: Long,
    val siteId: Long,
    val title: String,
    val theme: String,
    val special: String,
    val offering: String,
    val start: LocalDateTime,
    val status: WorshipStatus,
    val changed: LocalDateTime,
    val sent: LocalDateTime?,
    val created: LocalDateTime,
) : BusinessObject<Long>
