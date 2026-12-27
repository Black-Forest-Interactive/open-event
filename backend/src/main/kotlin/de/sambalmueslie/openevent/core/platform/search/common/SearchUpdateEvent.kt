package de.sambalmueslie.openevent.core.platform.search.common

data class SearchUpdateEvent<T>(
    val data: T,
    val type: ChangeType
)
