package de.sambalmueslie.openevent.core.platform.activity.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ActivitySourceChangeRequest(
    val key: String,
) : BusinessObjectChangeRequest
