package de.sambalmueslie.openevent.core.base.permission.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSetChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface PermissionSetStorage : Storage<Long, PermissionSet, PermissionSetChangeRequest> {
    fun assign(permissionSet: PermissionSet, account: Account)
    fun revoke(permissionSet: PermissionSet, account: Account)
    fun getAccounts(permissionSet: PermissionSet): List<Account>
    fun getByAccount(account: Account): List<PermissionSet>
}
