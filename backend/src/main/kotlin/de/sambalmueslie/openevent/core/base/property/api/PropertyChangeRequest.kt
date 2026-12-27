package de.sambalmueslie.openevent.core.base.property.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class PropertyChangeRequest(
    val name: String,
    val type: PropertyType,
    val minValue: Int? = null,
    val maxValue: Int? = null,
    val description: String = "",
) : BusinessObjectChangeRequest
