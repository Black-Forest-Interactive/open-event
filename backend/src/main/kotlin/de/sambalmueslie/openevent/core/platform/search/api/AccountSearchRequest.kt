package de.sambalmueslie.openevent.core.platform.search.api

data class AccountSearchRequest(
    val fullTextSearch: String,
) : SearchRequest
