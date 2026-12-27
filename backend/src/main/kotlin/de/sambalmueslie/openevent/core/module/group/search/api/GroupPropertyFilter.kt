package de.sambalmueslie.openevent.core.module.group.search.api

data class GroupPropertyFilter(
    val propertyId: Long,
    val value: String? = null,
    val min: Int? = null,
    val max: Int? = null,
)
