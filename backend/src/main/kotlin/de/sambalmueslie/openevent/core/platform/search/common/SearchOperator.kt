package de.sambalmueslie.openevent.core.platform.search.common

import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest
import de.sambalmueslie.openevent.core.platform.search.api.SearchResponse
import io.micronaut.data.model.Pageable

interface SearchOperator<T: Any, R : SearchRequest, S : SearchResponse<T>> {
    fun key(): String
    fun info(): SearchOperatorInfo
    fun setup()
    fun search(actor: Account, request: R, pageable: Pageable): S
}