package de.sambalmueslie.openevent.core.search.api

import de.sambalmueslie.openevent.core.member.api.MemberRole
import de.sambalmueslie.openevent.core.member.api.MemberStatus

data class MemberSearchRequest(
    val fullTextSearch: String = "",
    val groupIds: Set<Long> = emptySet(),
    val roles: Set<MemberRole> = emptySet(),
    val status: Set<MemberStatus> = emptySet(),
) : SearchRequest
