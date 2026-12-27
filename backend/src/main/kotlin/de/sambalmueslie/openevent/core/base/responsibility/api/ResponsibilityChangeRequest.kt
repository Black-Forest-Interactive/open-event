package de.sambalmueslie.openevent.core.base.responsibility.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ResponsibilityChangeRequest(
    val name: String,
) : BusinessObjectChangeRequest
