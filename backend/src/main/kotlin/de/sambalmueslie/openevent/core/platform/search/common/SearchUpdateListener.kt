package de.sambalmueslie.openevent.core.platform.search.common

interface SearchUpdateListener<T> {
    fun updateSearch(event: SearchUpdateEvent<T>)
}