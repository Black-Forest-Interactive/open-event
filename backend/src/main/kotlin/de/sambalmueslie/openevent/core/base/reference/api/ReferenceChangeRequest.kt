package de.sambalmueslie.openevent.core.base.reference.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class ReferenceChangeRequest(
    val title: String,
    val url: String,
    val section: String = "",
    val description: String = "",
) : BusinessObjectChangeRequest
