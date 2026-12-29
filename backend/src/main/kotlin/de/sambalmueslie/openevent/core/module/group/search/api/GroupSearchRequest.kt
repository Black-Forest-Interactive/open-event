package de.sambalmueslie.openevent.core.module.group.search.api

import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupType
import de.sambalmueslie.openevent.core.module.group.api.GroupVisibility
import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest
import java.time.DayOfWeek

data class GroupSearchRequest(
    val fullTextSearch: String = "",
    val types: Set<GroupType> = emptySet(),
    val status: Set<GroupStatus> = emptySet(),
    val areaIds: Set<Long> = emptySet(),
    val daysOfWeek: Set<DayOfWeek> = emptySet(),
    val dayTimes: Set<DayTime> = emptySet(),
    val categories: Set<String> = emptySet(),
    val audiences: Set<String> = emptySet(),
    val excludedCategories: Set<String> = emptySet(),
    val excludedAudiences: Set<String> = emptySet(),
    val properties: List<GroupPropertyFilter> = emptyList(),
    val ownGroups: Boolean = false,
    val openOnly: Boolean = false,
    val visibility: GroupVisibility? = null,
) : SearchRequest
