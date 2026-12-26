package de.sambalmueslie.openevent.core.search.api

import io.micronaut.data.model.Page

data class GroupSearchResponse(
    override val result: Page<GroupSearchEntry>
) : SearchResponse<GroupSearchEntry>
