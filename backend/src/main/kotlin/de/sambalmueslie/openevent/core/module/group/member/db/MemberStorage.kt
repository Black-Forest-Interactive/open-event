package de.sambalmueslie.openevent.core.module.group.member.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface MemberStorage : Storage<Long, Member, MemberChangeRequest> {
    fun resetCache()
    fun create(request: MemberChangeRequest, account: Account, group: Group): Member
    fun get(group: Group): List<Member>
    fun getByAccount(account: Account): List<Member>
    fun findByAccount(group: Group, account: Account): Member?
    fun getResponsibilities(members: List<Member>): Map<Long, List<Responsibility>>
    fun setResponsibilities(member: Member, responsibilities: List<Responsibility>)
}
