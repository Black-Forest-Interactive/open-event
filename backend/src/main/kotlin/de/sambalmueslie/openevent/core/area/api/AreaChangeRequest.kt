package de.sambalmueslie.openevent.core.area.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class AreaChangeRequest(
    val name: String,
    val lat: Double,
    val lon: Double,
    val radius: Int,
) : BusinessObjectChangeRequest
