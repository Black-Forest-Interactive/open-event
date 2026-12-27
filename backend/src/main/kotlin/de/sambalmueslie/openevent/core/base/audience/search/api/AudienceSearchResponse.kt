package de.sambalmueslie.openevent.core.base.audience.search.api

import de.sambalmueslie.openevent.core.base.audience.api.Audience
import de.sambalmueslie.openevent.core.platform.search.api.SearchResponse
import io.micronaut.data.model.Page

data class AudienceSearchResponse(
    override val result: Page<Audience>
) : SearchResponse<Audience>
