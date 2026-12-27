package de.sambalmueslie.openevent.core.base.area.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class AreaChangeRequest(
    val name: String,
    val lat: Double,
    val lon: Double,
    val radius: Int,
) : BusinessObjectChangeRequest
