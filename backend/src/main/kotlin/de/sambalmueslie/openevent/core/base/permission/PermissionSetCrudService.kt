package de.sambalmueslie.openevent.core.base.permission

import de.sambalmueslie.openevent.common.BaseCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.base.permission.db.PermissionSetStorage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import jakarta.inject.Singleton

@Singleton
class PermissionSetCrudService(
    private val storage: PermissionSetStorage
) : BaseCrudService<Long, PermissionSet, PermissionSetChangeRequest, PermissionSetChangeListener>(storage) {

    companion object {
        private const val MAX_NAME_LENGTH = 255
    }

    fun assign(permissionSet: PermissionSet, account: Account) {
        storage.assign(permissionSet, account)
    }

    fun revoke(permissionSet: PermissionSet, account: Account) {
        storage.revoke(permissionSet, account)
    }

    fun getAccounts(permissionSet: PermissionSet): List<Account> {
        return storage.getAccounts(permissionSet)
    }

    fun getByAccount(account: Account): List<PermissionSet> {
        return storage.getByAccount(account)
    }

    override fun isValid(request: PermissionSetChangeRequest) {
        if (request.name.isBlank()) throw InvalidRequestException("Name cannot be blank")
        if (request.name.length > MAX_NAME_LENGTH) throw InvalidRequestException("Name is too long")
    }
}
