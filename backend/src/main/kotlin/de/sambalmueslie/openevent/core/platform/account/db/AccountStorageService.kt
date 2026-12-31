package de.sambalmueslie.openevent.core.platform.account.db


import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.common.SimpleDataObjectConverter
import de.sambalmueslie.openevent.common.findByIdOrNull
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.ProfileStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDetails
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.time.LocalDateTime

@Singleton
class AccountStorageService(
    private val repository: AccountRepository,
    private val profileStorage: ProfileStorage,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
) : BaseStorageService<Long, Account, AccountChangeRequest, AccountData>(
    repository,
    SimpleDataObjectConverter(),
    cacheService,
    Account::class,
    logger
), AccountStorage {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(AccountStorageService::class.java)
        private const val SERVICE_ACCOUNT = "service_account"
    }

    override fun createServiceAccount(request: AccountChangeRequest): Account {
        return create(request, mapOf(Pair(SERVICE_ACCOUNT, true)))
    }

    override fun createData(request: AccountChangeRequest, properties: Map<String, Any>): AccountData {
        val serviceAccount = properties[SERVICE_ACCOUNT] as? Boolean ?: false
        val idpLinked = !request.externalId.isNullOrBlank()
        logger.info("Create account $request")
        return AccountData.create(request, serviceAccount, idpLinked, timeProvider.now())
    }

    override fun updateData(data: AccountData, request: AccountChangeRequest): AccountData {
        return data.update(request, timeProvider.now())
    }

    override fun findByExternalId(externalId: String): Account? {
        return repository.findByExternalId(externalId)?.convert()
    }

    override fun findByName(name: String, pageable: Pageable): Page<Account> {
        return repository.findByName(name, pageable).map { it.convert() }
    }

    override fun findByEmail(email: String): Account? {
        if (email.isBlank()) return null
        return repository.findByEmail(email)?.convert()
    }

    fun getInfo(id: Long): AccountInfo? {
        val account = get(id) ?: return null
        return getInfo(account)
    }

    fun getInfoByIds(ids: Set<Long>): List<AccountInfo> {
        val accounts = repository.findByIdIn(ids)
        val profiles = profileStorage.findByIdIn(ids).associateBy { it.id }
        return accounts.map { AccountInfo.create(it, profiles[it.id]) }
    }

    override fun getInfos(pageable: Pageable): Page<AccountInfo> {
        val accounts = repository.findAll(pageable)
        val ids = accounts.map { it.id }.toSet()
        val profiles = profileStorage.findByIdIn(ids).associateBy { it.id }
        return accounts.map { AccountInfo.create(it, profiles[it.id]) }
    }

    override fun getInfo(account: Account): AccountInfo {
        val profile = profileStorage.get(account.id)
        return AccountInfo.create(account, profile)
    }

    override fun setExternalId(id: Long, value: PatchRequest<String>): Account? {
        return patchData(id) { it.setExternalId(value.value, timeProvider.now()) }
    }

    override fun getByStatus(status: AccountStatus, pageable: Pageable): Page<Account> {
        val page = when (status) {
            AccountStatus.NEW -> repository.findByStatusAndExternalIdIsNotNullAndServiceAccountFalseOrderByCreatedDesc(status, pageable)
            else -> repository.findByStatusAndServiceAccountFalseOrderByCreatedDesc(status, pageable)
        }
        return page.map { it.convert() }
    }

    override fun searchByStatus(status: AccountStatus, search: String, pageable: Pageable): Page<Account> {
        val pattern = "%" + search.replace(Regex("[\\\\%_]")) { "\\" + it.value } + "%"
        return repository.searchByStatus(status.name, pattern, pageable).map { it.convert() }
    }

    override fun getUnusedSince(date: LocalDateTime): List<Account> {
        return repository.findByStatusInAndExternalIdIsNotNullAndServiceAccountFalseAndLastLoginDateBefore(setOf(AccountStatus.NEW, AccountStatus.CONFIRMED), date).map { it.convert() }
    }

    override fun confirm(id: Long, actor: Account): Account? {
        return patchData(id) { it.confirm(actor.id, timeProvider.now()) }
    }

    override fun disable(id: Long, actor: Account, request: AccountDisableRequest): Account? {
        return patchData(id) { it.disable(actor.id, request, timeProvider.now()) }
    }

    override fun enable(id: Long): Account? {
        return patchData(id) { it.enable(timeProvider.now()) }
    }

    override fun getDisabledInfo(id: Long): AccountDisabledInfo? {
        return repository.findByIdOrNull(id)?.toDisabledInfo()
    }

    override fun setInactive(id: Long): Account? {
        return patchData(id) { it.markInactive(timeProvider.now()) }
    }

    override fun updateLastLoginDate(account: Account): Account? {
        return patchData(account.id) { it.login(timeProvider.now()) }
    }

    fun getDetails(id: Long): AccountDetails? {
        val account = get(id) ?: return null
        return getDetails(account)
    }

    fun getDetails(account: Account): AccountDetails {
        val profile = profileStorage.get(account.id)
        return AccountDetails.create(account, profile)
    }

    fun getDetailsByIds(ids: Set<Long>): List<AccountDetails> {
        val accounts = repository.findByIdIn(ids)
        val profiles = profileStorage.findByIdIn(ids).associateBy { it.id }
        return accounts.map { AccountDetails.create(it, profiles[it.id]) }
    }


}
