package de.sambalmueslie.openevent.core.platform.activity.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ActivityTypeChangeRequest(
    val key: String,
) : BusinessObjectChangeRequest
