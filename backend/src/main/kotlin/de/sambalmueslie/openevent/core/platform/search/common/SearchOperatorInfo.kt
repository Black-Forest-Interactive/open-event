package de.sambalmueslie.openevent.core.platform.search.common

data class SearchOperatorInfo(
    val key: String,
    val name: String,
    val status: SearchOperatorStatus,
    val statistics: SearchOperatorStats
)
