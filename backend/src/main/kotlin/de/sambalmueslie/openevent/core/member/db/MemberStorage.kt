package de.sambalmueslie.openevent.core.member.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.group.api.Group
import de.sambalmueslie.openevent.core.member.api.Member
import de.sambalmueslie.openevent.core.member.api.MemberChangeRequest

interface MemberStorage : Storage<Long, Member, MemberChangeRequest> {
    fun create(request: MemberChangeRequest, account: Account, group: Group): Member
    fun get(group: Group): List<Member>
    fun findByAccount(group: Group, account: Account): Member?
}
