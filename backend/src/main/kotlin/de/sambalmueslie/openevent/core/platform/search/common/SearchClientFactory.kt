package de.sambalmueslie.openevent.core.platform.search.common

import com.jillesvangurp.ktsearch.SearchClient

interface SearchClientFactory {
    fun getClient(): SearchClient
}