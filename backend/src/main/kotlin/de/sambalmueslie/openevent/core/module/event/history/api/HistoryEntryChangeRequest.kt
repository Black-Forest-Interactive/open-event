package de.sambalmueslie.openevent.core.module.event.history.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class HistoryEntryChangeRequest(
    val type: HistoryEntryType,
    val message: String,
    val source: HistoryEntrySource,
    val info: String
) : BusinessObjectChangeRequest
