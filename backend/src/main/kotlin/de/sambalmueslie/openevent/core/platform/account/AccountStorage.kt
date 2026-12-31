package de.sambalmueslie.openevent.core.platform.account

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountChangeRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisableRequest
import de.sambalmueslie.openevent.core.platform.account.api.AccountDisabledInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable
import java.time.LocalDateTime

interface AccountStorage : Storage<Long, Account, AccountChangeRequest> {
    fun findByExternalId(externalId: String): Account?
    fun findByName(name: String, pageable: Pageable): Page<Account>
    fun findByEmail(email: String): Account?
    fun createServiceAccount(request: AccountChangeRequest): Account
    fun updateLastLoginDate(account: Account): Account?

    fun getInfos(pageable: Pageable): Page<AccountInfo>
    fun getInfo(account: Account): AccountInfo

    fun getByStatus(status: AccountStatus, pageable: Pageable): Page<Account>
    fun searchByStatus(status: AccountStatus, search: String, pageable: Pageable): Page<Account>
    fun getUnusedSince(date: LocalDateTime): List<Account>
    fun confirm(id: Long, actor: Account): Account?
    fun disable(id: Long, actor: Account, request: AccountDisableRequest): Account?
    fun enable(id: Long): Account?
    fun getDisabledInfo(id: Long): AccountDisabledInfo?
    fun setInactive(id: Long): Account?

    fun setExternalId(id: Long, value: PatchRequest<String>): Account?
}
