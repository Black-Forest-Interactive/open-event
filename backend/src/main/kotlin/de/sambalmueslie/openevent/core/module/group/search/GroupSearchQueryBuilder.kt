package de.sambalmueslie.openevent.core.module.group.search

import com.jillesvangurp.searchdsls.querydsl.*
import de.sambalmueslie.openevent.core.module.group.api.GroupAvailability
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.api.GroupVisibility
import de.sambalmueslie.openevent.core.module.group.search.api.DayTime
import de.sambalmueslie.openevent.core.module.group.search.api.GroupPropertyFilter
import de.sambalmueslie.openevent.core.module.group.search.api.GroupSearchRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.search.common.SearchQueryBuilder
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import java.time.DayOfWeek
import kotlin.reflect.KProperty

@Singleton
class GroupSearchQueryBuilder : SearchQueryBuilder<GroupSearchRequest> {

    override fun buildSearchQuery(
        pageable: Pageable,
        request: GroupSearchRequest,
        actor: Account
    ): SearchDSL.() -> Unit = {
        val actorId = actor.id.toString()
        from = pageable.offset.toInt()
        resultSize = pageable.size
        trackTotalHits = "true"
        query = bool {
            if (request.fullTextSearch.isNotBlank()) {
                put("minimum_should_match", 1)
                should(
                    match(GroupSearchEntryData::title, request.fullTextSearch) { boost = 2.0 },
                    matchBoolPrefix(GroupSearchEntryData::title, request.fullTextSearch),
                    match(GroupSearchEntryData::shortText, request.fullTextSearch),
                    match(GroupSearchEntryData::longText, request.fullTextSearch),
                    matchBoolPrefix(GroupSearchEntryData::areaName, request.fullTextSearch),
                    match(GroupSearchEntryData::categories, request.fullTextSearch)
                )
            }
            if (request.types.isNotEmpty()) {
                filter(terms(GroupSearchEntryData::type, request.types.map { it.name }))
            }
            if (request.status.isNotEmpty()) {
                filter(terms(GroupSearchEntryData::status, request.status.map { it.name }))
            }
            if (request.areaIds.isNotEmpty()) {
                filter(terms(GroupSearchEntryData::areaId, request.areaIds.map { it.toString() }))
            }
            if (request.daysOfWeek.isNotEmpty() || request.dayTimes.isNotEmpty()) {
                filter(scheduleQuery(request.daysOfWeek, request.dayTimes))
            }
            if (request.categories.isNotEmpty()) {
                filter(terms(GroupSearchEntryData::categories, request.categories))
            }
            if (request.audiences.isNotEmpty()) {
                filter(terms(GroupSearchEntryData::audiences, request.audiences))
            }
            if (request.excludedCategories.isNotEmpty()) {
                mustNot(terms(GroupSearchEntryData::categories, request.excludedCategories))
            }
            if (request.excludedAudiences.isNotEmpty()) {
                mustNot(terms(GroupSearchEntryData::audiences, request.excludedAudiences))
            }
            request.properties.forEach { filter(propertyQuery(it)) }
            if (request.openOnly) {
                filter(term(GroupSearchEntryData::availability, GroupAvailability.OPEN.name))
            }
            if (request.ownGroups) {
                filter(bool {
                    put("minimum_should_match", 1)
                    should(
                        term(GroupSearchEntryData::members, actorId),
                        term(GroupSearchEntryData::requests, actorId)
                    )
                })
            }
            if (request.visibility != null) {
                filter(reachableQuery(request.visibility, actorId), publishedQuery(request.visibility, actorId))
            }
        }
        sort {
            if (pageable.isSorted) {
                pageable.orderBy.forEach { order ->
                    val field = if (order.property == GroupSearchEntryData::title.name) GroupFieldMappingProvider.TITLE_SORT_FIELD else order.property
                    add(field, if (order.isAscending) SortOrder.ASC else SortOrder.DESC)
                }
            } else {
                if (request.fullTextSearch.isNotBlank()) add("_score", SortOrder.DESC)
                add(GroupFieldMappingProvider.TITLE_SORT_FIELD, SortOrder.ASC)
                add(GroupSearchEntryData::id, SortOrder.ASC)
            }
        }
    }

    private fun SearchDSL.reachableQuery(visibility: GroupVisibility, actorId: String) = bool {
        put("minimum_should_match", 1)
        should(bool {
            filter(exists(GroupSearchEntryData::siteId.name))
            should(
                term(GroupSearchEntryData::members, actorId),
                term(GroupSearchEntryData::requests, actorId)
            )
            put("minimum_should_match", 1)
        })
        if (visibility.readableSiteIds.isNotEmpty()) {
            should(terms(GroupSearchEntryData::siteId, visibility.readableSiteIds.map { it.toString() }))
        }
        if (visibility.readAll) {
            should(bool { mustNot(exists(GroupSearchEntryData::siteId.name)) })
            if (visibility.activeSiteIds.isNotEmpty()) {
                should(bool {
                    filter(
                        term(GroupSearchEntryData::visibleForAll, true.toString()),
                        terms(GroupSearchEntryData::siteId, visibility.activeSiteIds.map { it.toString() })
                    )
                })
            }
        }
    }

    private fun SearchDSL.publishedQuery(visibility: GroupVisibility, actorId: String) = bool {
        put("minimum_should_match", 1)
        should(
            bool { mustNot(term(GroupSearchEntryData::status, GroupStatus.DRAFT.name)) },
            term(GroupSearchEntryData::leaders, actorId),
            term(GroupSearchEntryData::hosts, actorId)
        )
        if (visibility.managedSiteIds.isNotEmpty()) {
            should(terms(GroupSearchEntryData::siteId, visibility.managedSiteIds.map { it.toString() }))
        }
    }

    private fun SearchDSL.scheduleQuery(daysOfWeek: Set<DayOfWeek>, dayTimes: Set<DayTime>) = nested {
        path = GroupSearchEntryData::schedules.name
        query = bool {
            if (daysOfWeek.isNotEmpty()) {
                filter(terms(schedule(GroupScheduleSearchEntryData::dayOfWeek), daysOfWeek.map { it.name }))
            }
            if (dayTimes.isNotEmpty()) {
                filter(bool {
                    put("minimum_should_match", 1)
                    dayTimes.forEach {
                        should(range(schedule(GroupScheduleSearchEntryData::startHour)) {
                            gte = it.fromHour
                            lt = it.toHour
                        })
                    }
                })
            }
        }
    }

    private fun SearchDSL.propertyQuery(filter: GroupPropertyFilter) = nested {
        path = GroupSearchEntryData::properties.name
        query = bool {
            filter(term(property(GroupPropertySearchEntryData::id), filter.propertyId.toString()))
            if (filter.value != null) {
                filter(term(property(GroupPropertySearchEntryData::value), filter.value))
            }
            if (filter.min != null || filter.max != null) {
                filter(range(property(GroupPropertySearchEntryData::numberValue)) {
                    if (filter.min != null) gte = filter.min
                    if (filter.max != null) lte = filter.max
                })
            }
        }
    }

    private fun schedule(field: KProperty<*>) = "${GroupSearchEntryData::schedules.name}.${field.name}"

    private fun property(field: KProperty<*>) = "${GroupSearchEntryData::properties.name}.${field.name}"
}
