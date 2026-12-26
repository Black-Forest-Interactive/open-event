package de.sambalmueslie.openevent.core.search.api

import io.micronaut.data.model.Page

data class MemberSearchResponse(
    override val result: Page<MemberSearchEntry>
) : SearchResponse<MemberSearchEntry>
