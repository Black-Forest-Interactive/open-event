package de.sambalmueslie.openevent.core.base.category.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class CategoryChangeRequest(
    val name: String,
    val iconUrl: String
) : BusinessObjectChangeRequest
