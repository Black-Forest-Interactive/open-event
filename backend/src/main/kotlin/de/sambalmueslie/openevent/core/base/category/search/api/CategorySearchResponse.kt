package de.sambalmueslie.openevent.core.base.category.search.api

import de.sambalmueslie.openevent.core.base.category.api.Category
import de.sambalmueslie.openevent.core.platform.search.api.SearchResponse
import io.micronaut.data.model.Page

data class CategorySearchResponse(
    override val result: Page<Category>
) : SearchResponse<Category>
