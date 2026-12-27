package de.sambalmueslie.openevent.core.module.group.search

import com.jillesvangurp.searchdsls.querydsl.*
import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.search.common.SearchQueryBuilder
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton

@Singleton
class MemberSearchQueryBuilder : SearchQueryBuilder<MemberSearchRequest> {
    override fun buildSearchQuery(
        pageable: Pageable,
        request: MemberSearchRequest,
        actor: Account
    ): SearchDSL.() -> Unit = {
        from = pageable.offset.toInt()
        resultSize = pageable.size
        trackTotalHits = "true"
        query = bool {
            if (request.fullTextSearch.isBlank()) {
                filter(matchAll())
            } else {
                must(multiMatch(
                    request.fullTextSearch,
                    MemberSearchEntryData::name,
                    MemberSearchEntryData::firstName,
                    MemberSearchEntryData::lastName,
                    MemberSearchEntryData::email,
                    MemberSearchEntryData::phone,
                    MemberSearchEntryData::mobile,
                    MemberSearchEntryData::note
                ) {
                    type = MultiMatchType.phrase_prefix
                })
            }
            if (request.groupIds.isNotEmpty()) {
                filter(terms(MemberSearchEntryData::groupId, request.groupIds.map { it.toString() }))
            }
            if (request.roles.isNotEmpty()) {
                filter(terms(MemberSearchEntryData::role, request.roles.map { it.name }))
            }
            if (request.status.isNotEmpty()) {
                filter(terms(MemberSearchEntryData::status, request.status.map { it.name }))
            }
        }
        sort {
            add("_score", SortOrder.DESC)
            add(MemberSearchEntryData::id, SortOrder.ASC)
        }
    }
}
