package de.sambalmueslie.openevent.core.module.group.search.api

import de.sambalmueslie.openevent.core.module.group.member.api.MemberRole
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest

data class MemberSearchRequest(
    val fullTextSearch: String = "",
    val groupIds: Set<Long> = emptySet(),
    val roles: Set<MemberRole> = emptySet(),
    val status: Set<MemberStatus> = emptySet(),
) : SearchRequest
