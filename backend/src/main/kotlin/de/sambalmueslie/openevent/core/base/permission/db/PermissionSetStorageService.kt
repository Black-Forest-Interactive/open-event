package de.sambalmueslie.openevent.core.base.permission.db

import de.sambalmueslie.openevent.common.BaseStorageService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.infrastructure.cache.CacheService
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class PermissionSetStorageService(
    repository: PermissionSetRepository,
    converter: PermissionSetConverter,
    cacheService: CacheService,
    private val timeProvider: TimeProvider,
    private val accountRelationService: PermissionSetAccountRelationService,
) : BaseStorageService<Long, PermissionSet, PermissionSetChangeRequest, PermissionSetData>(repository, converter, cacheService, PermissionSet::class, logger), PermissionSetStorage {
    companion object {
        private val logger: Logger = LoggerFactory.getLogger(PermissionSetStorageService::class.java)
    }

    override fun createData(request: PermissionSetChangeRequest, properties: Map<String, Any>): PermissionSetData {
        return PermissionSetData.create(request, timeProvider.now())
    }

    override fun updateData(data: PermissionSetData, request: PermissionSetChangeRequest): PermissionSetData {
        return data.update(request, timeProvider.now())
    }

    override fun assign(permissionSet: PermissionSet, account: Account) {
        accountRelationService.assign(permissionSet, account)
    }

    override fun revoke(permissionSet: PermissionSet, account: Account) {
        accountRelationService.revoke(permissionSet, account)
    }

    override fun getAccounts(permissionSet: PermissionSet): List<Account> {
        return accountRelationService.getAccounts(permissionSet)
    }

    override fun getByAccount(account: Account): List<PermissionSet> {
        return getByIds(accountRelationService.getPermissionSetIds(account)).sortedBy { it.id }
    }

    override fun deleteDependencies(data: PermissionSetData) {
        accountRelationService.delete(data)
    }
}
