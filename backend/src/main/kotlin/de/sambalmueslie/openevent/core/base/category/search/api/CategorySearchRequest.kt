package de.sambalmueslie.openevent.core.base.category.search.api

import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest

data class CategorySearchRequest(
    val fullTextSearch: String,
) : SearchRequest
