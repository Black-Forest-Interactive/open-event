package de.sambalmueslie.openevent.core.responsibility.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ResponsibilityChangeRequest(
    val name: String,
) : BusinessObjectChangeRequest
