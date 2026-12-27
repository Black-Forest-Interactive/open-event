package de.sambalmueslie.openevent.core.platform.search.common

enum class SearchOperatorStatus {
    IDLE,
    UNKNOWN,
    CREATE_INDEX,
    INITIAL_LOAD,
    READY
}