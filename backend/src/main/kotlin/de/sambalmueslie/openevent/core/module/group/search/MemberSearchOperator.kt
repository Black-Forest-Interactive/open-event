package de.sambalmueslie.openevent.core.module.group.search

import com.jillesvangurp.ktsearch.SearchResponse
import com.jillesvangurp.ktsearch.parseHit
import com.jillesvangurp.ktsearch.total
import de.sambalmueslie.openevent.config.OpenSearchConfig
import de.sambalmueslie.openevent.core.module.group.GroupCrudService
import de.sambalmueslie.openevent.core.module.group.member.MemberChangeListener
import de.sambalmueslie.openevent.core.module.group.member.MemberCrudService
import de.sambalmueslie.openevent.core.module.group.member.api.Member
import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchEntry
import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchRequest
import de.sambalmueslie.openevent.core.module.group.search.api.MemberSearchResponse
import de.sambalmueslie.openevent.core.platform.account.AccountChangeListener
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.ProfileChangeListener
import de.sambalmueslie.openevent.core.platform.account.ProfileCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.Profile
import de.sambalmueslie.openevent.core.platform.search.api.SearchRequest
import de.sambalmueslie.openevent.core.platform.search.common.BaseOpenSearchOperator
import de.sambalmueslie.openevent.core.platform.search.common.SearchClientFactory
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
open class MemberSearchOperator(
    private val service: MemberCrudService,
    private val groupService: GroupCrudService,
    private val accountService: AccountCrudService,
    private val profileService: ProfileCrudService,

    private val fieldMapping: MemberFieldMappingProvider,
    private val queryBuilder: MemberSearchQueryBuilder,
    config: OpenSearchConfig,
    openSearch: SearchClientFactory,
) : BaseOpenSearchOperator<MemberSearchEntry, MemberSearchRequest, MemberSearchResponse>(openSearch, "member", config, logger) {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(MemberSearchOperator::class.java)
    }

    init {
        service.register(object : MemberChangeListener {
            override fun handleCreated(actor: Account, obj: Member) = handleChanged(obj)
            override fun handleUpdated(actor: Account, obj: Member) = handleChanged(obj)
            override fun handleDeleted(actor: Account, obj: Member) = deleteDocument(obj.id.toString())
        })
        accountService.register(object : AccountChangeListener {
            override fun handleUpdated(actor: Account, obj: Account) = handleAccountChanged(obj)
        })
        profileService.register(object : ProfileChangeListener {
            override fun handleCreated(actor: Account, obj: Profile) = handleProfileChanged(obj)
            override fun handleUpdated(actor: Account, obj: Profile) = handleProfileChanged(obj)
        })
    }

    private fun handleProfileChanged(profile: Profile) {
        accountService.get(profile.id)?.let { handleAccountChanged(it) }
    }

    private fun handleAccountChanged(account: Account) {
        service.getByAccount(account).forEach { handleChanged(it) }
    }

    private fun handleChanged(member: Member) {
        val account = accountService.get(member.accountId) ?: return
        updateDocument(convert(member, account, profileService.getForAccount(account)), false)
    }

    override fun getFieldMappingProvider() = fieldMapping
    override fun getSearchQueryBuilder() = queryBuilder

    override fun initialLoadPage(pageable: Pageable): Page<Pair<String, String>> {
        val members = service.getAll(pageable)
        val accountIds = members.map { it.accountId }.toSet()
        val accounts = accountService.getByIds(accountIds).associateBy { it.id }
        val profiles = profileService.getByIds(accountIds).associateBy { it.id }
        return members.map { convert(it, accounts.getValue(it.accountId), profiles[it.accountId]) }
    }

    private fun convert(member: Member, account: Account, profile: Profile?): Pair<String, String> {
        val input = MemberSearchEntryData.create(member, account, profile)
        return Pair(input.id, mapper.writeValueAsString(input))
    }

    override fun processSearchResponse(
        actor: Account,
        request: SearchRequest,
        response: SearchResponse,
        pageable: Pageable
    ): MemberSearchResponse {
        val data = response.hits?.hits?.map { it.parseHit<MemberSearchEntryData>() } ?: emptyList()
        val groups = groupService.getByIds(data.map { it.groupId }.toSet()).associateBy { it.id }
        val content = data.map { it.convert(groups[it.groupId]?.title ?: "") }
        return MemberSearchResponse(Page.of(content, pageable, response.total))
    }
}
