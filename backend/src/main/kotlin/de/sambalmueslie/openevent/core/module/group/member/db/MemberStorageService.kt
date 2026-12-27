package de.sambalmueslie.openevent.core.module.group.member.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.responsibility.api.Responsibility
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.member.api.MemberChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class MemberStorageService(
    private val repository: MemberRepository,
    private val converter: MemberConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
    private val responsibilityRelationService: MemberResponsibilityRelationService,
) : BaseStorageService<Long, Member, MemberChangeRequest, MemberData>(repository, converter, cacheService, Member::class, logger), MemberStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(MemberStorageService::class.java)
        private const val ACCOUNT_REFERENCE = "account"
        private const val GROUP_REFERENCE = "group"
    }

    override fun resetCache() {
        invalidateAll()
    }

    override fun create(request: MemberChangeRequest, account: Account, group: Group): Member {
        return create(
            request, mapOf(
                Pair(ACCOUNT_REFERENCE, account),
                Pair(GROUP_REFERENCE, group),
            )
        )
    }

    override fun createData(request: MemberChangeRequest, properties: Map<String, Any>): MemberData {
        val account = properties[ACCOUNT_REFERENCE] as? Account ?: throw InvalidRequestException("Cannot find account")
        val group = properties[GROUP_REFERENCE] as? Group ?: throw InvalidRequestException("Cannot find group")
        if (repository.existsByGroupIdAndAccountId(group.id, account.id)) {
            throw InvalidRequestException("Account ${account.id} is already member of group ${group.id}")
        }
        return MemberData.create(account, group, request, timeProvider.now())
    }

    override fun updateData(data: MemberData, request: MemberChangeRequest): MemberData {
        return data.update(request, timeProvider.now())
    }

    override fun get(group: Group): List<Member> {
        return repository.findByGroupId(group.id).let { converter.convert(it) }
    }

    override fun getByAccount(account: Account): List<Member> {
        return repository.findByAccountId(account.id).let { converter.convert(it) }
    }

    override fun findByAccount(group: Group, account: Account): Member? {
        return repository.findByGroupIdAndAccountId(group.id, account.id)?.let { converter.convert(it) }
    }

    override fun getResponsibilities(members: List<Member>): Map<Long, List<Responsibility>> {
        return responsibilityRelationService.get(members)
    }

    override fun setResponsibilities(member: Member, responsibilities: List<Responsibility>) {
        responsibilityRelationService.set(member, responsibilities)
    }
}
