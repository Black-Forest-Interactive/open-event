package de.sambalmueslie.openevent.core.base.property.api

import de.sambalmueslie.openevent.common.BusinessObject

data class Property(
    override val id: Long,
    val name: String,
    val type: PropertyType,
    val minValue: Int?,
    val maxValue: Int?,
    val description: String,
) : BusinessObject<Long>
