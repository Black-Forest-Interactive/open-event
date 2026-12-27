package de.sambalmueslie.openevent.core.base.area.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Area(
    override val id: Long,
    val name: String,
    val lat: Double,
    val lon: Double,
    val radius: Int,
) : BusinessObject<Long>
