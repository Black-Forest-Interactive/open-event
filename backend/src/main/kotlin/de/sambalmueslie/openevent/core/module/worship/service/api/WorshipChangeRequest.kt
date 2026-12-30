package de.sambalmueslie.openevent.core.module.worship.service.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import java.time.LocalDateTime

data class WorshipChangeRequest(
    val title: String,
    val start: LocalDateTime,
    val theme: String = "",
    val special: String = "",
    val offering: String = "",
    val people: List<WorshipPersonChangeRequest> = emptyList(),
    val copyFrom: Long? = null,
) : BusinessObjectChangeRequest
