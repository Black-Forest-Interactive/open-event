package de.sambalmueslie.openevent.core.base.permission.db

import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.platform.account.AccountStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import jakarta.inject.Singleton

@Singleton
class PermissionSetAccountRelationService(
    private val repository: PermissionSetAccountRelationRepository,
    private val accountStorage: AccountStorage,
) {

    fun assign(permissionSet: PermissionSet, account: Account) {
        if (repository.existsByPermissionSetIdAndAccountId(permissionSet.id, account.id)) return
        repository.save(PermissionSetAccountRelation(permissionSet.id, account.id))
    }

    fun revoke(permissionSet: PermissionSet, account: Account) {
        repository.deleteByPermissionSetIdAndAccountId(permissionSet.id, account.id)
    }

    fun getAccounts(permissionSet: PermissionSet): List<Account> {
        val accountIds = repository.findByPermissionSetId(permissionSet.id).map { it.accountId }.toSet()
        return accountStorage.getByIds(accountIds).sortedBy { it.id }
    }

    fun getPermissionSetIds(account: Account): Set<Long> {
        return repository.findByAccountId(account.id).map { it.permissionSetId }.toSet()
    }

    fun delete(data: PermissionSetData) {
        repository.deleteByPermissionSetId(data.id)
    }
}
