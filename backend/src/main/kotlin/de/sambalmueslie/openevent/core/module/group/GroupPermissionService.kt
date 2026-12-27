package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.core.base.permission.PermissionSetCrudService
import de.sambalmueslie.openevent.core.base.permission.api.PermissionSet
import de.sambalmueslie.openevent.core.module.group.api.GroupStatus
import de.sambalmueslie.openevent.core.module.group.db.GroupStorage
import de.sambalmueslie.openevent.core.module.group.member.api.MemberStatus
import de.sambalmueslie.openevent.core.module.group.member.db.MemberStorage
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.transaction.TransactionOperations
import jakarta.inject.Singleton
import java.sql.Connection

@Singleton
class GroupPermissionService(
    private val groupStorage: GroupStorage,
    private val memberStorage: MemberStorage,
    private val permissionSetService: PermissionSetCrudService,
    private val accountService: AccountCrudService,
    private val transactions: TransactionOperations<Connection>,
) {

    fun <T> syncAfter(accountIds: Set<Long>, change: () -> T): T {
        try {
            return transactions.executeWrite {
                val before = accountService.getByIds(accountIds).associateWith { getByMemberships(it) }
                val result = change()
                before.forEach { (account, permissionSets) -> sync(account, permissionSets) }
                result
            }
        } catch (e: Exception) {
            groupStorage.resetCache()
            memberStorage.resetCache()
            throw e
        }
    }

    private fun sync(account: Account, before: Set<PermissionSet>) {
        val after = getByMemberships(account)
        (before - after).forEach { permissionSetService.revoke(it, account) }
        (after - before).forEach { permissionSetService.assign(it, account) }
    }

    private fun getByMemberships(account: Account): Set<PermissionSet> {
        val groupIds = memberStorage.getByAccount(account).filter { it.status == MemberStatus.ACTIVE }.map { it.groupId }.toSet()
        val groups = groupStorage.getByIds(groupIds).filter { it.status == GroupStatus.ACTIVE }
        return groupStorage.getPermissionSets(groups).toSet()
    }
}
