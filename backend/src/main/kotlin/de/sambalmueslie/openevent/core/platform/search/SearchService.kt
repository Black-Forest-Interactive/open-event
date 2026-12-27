package de.sambalmueslie.openevent.core.platform.search

import de.sambalmueslie.openevent.core.platform.search.common.SearchOperator
import de.sambalmueslie.openevent.core.platform.search.common.SearchOperatorInfo
import io.micronaut.context.annotation.Context

@Context
class SearchService(operators: List<SearchOperator<*, *, *>>) {

    private val operators = operators.sortedBy { it.key() }.associateBy { it.key() }

    fun getInfo() = operators.values.map { it.info() }
    fun getInfo(key: String) = operators[key]?.info()

    fun setup(key: String): SearchOperatorInfo? {
        val operator = operators[key] ?: return null
        operator.setup()
        return operator.info()
    }
}
