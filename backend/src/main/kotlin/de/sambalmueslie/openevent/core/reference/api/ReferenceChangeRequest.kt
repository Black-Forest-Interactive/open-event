package de.sambalmueslie.openevent.core.reference.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ReferenceChangeRequest(
    val title: String,
    val url: String,
) : BusinessObjectChangeRequest
