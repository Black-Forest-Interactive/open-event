package de.sambalmueslie.openevent.core.base.audience.search.api

import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest

data class AudienceSearchRequest(
    val fullTextSearch: String,
) : SearchRequest
