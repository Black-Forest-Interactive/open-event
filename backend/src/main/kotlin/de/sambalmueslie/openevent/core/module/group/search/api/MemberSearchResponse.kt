package de.sambalmueslie.openevent.core.module.group.search.api

import de.sambalmueslie.openevent.core.platform.search.api.SearchResponse
import io.micronaut.data.model.Page

data class MemberSearchResponse(
    override val result: Page<MemberSearchEntry>
) : SearchResponse<MemberSearchEntry>
