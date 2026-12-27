package de.sambalmueslie.openevent.core.module.event.finder.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest
import de.sambalmueslie.openevent.core.module.event.search.api.EventSearchRequest

data class FinderChangeRequest(
    val name: String,
    val request: EventSearchRequest,
) : BusinessObjectChangeRequest
