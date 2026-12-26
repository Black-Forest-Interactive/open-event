package de.sambalmueslie.openevent.core.search.api

data class GroupPropertyFilter(
    val propertyId: Long,
    val value: String? = null,
    val min: Int? = null,
    val max: Int? = null,
)
