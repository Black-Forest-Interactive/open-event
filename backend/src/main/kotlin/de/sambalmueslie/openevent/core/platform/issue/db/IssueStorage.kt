package de.sambalmueslie.openevent.core.platform.issue.db

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.issue.api.Issue
import de.sambalmueslie.openevent.core.platform.issue.api.IssueChangeRequest
import de.sambalmueslie.openevent.core.platform.issue.api.IssueStatus
import io.micronaut.data.model.Page
import io.micronaut.data.model.Pageable

interface IssueStorage : Storage<Long, Issue, IssueChangeRequest> {
    fun create(request: IssueChangeRequest, account: Account, clientIp: String, userAgent: String): Issue
    fun findByAccount(account: Account, pageable: Pageable): Page<Issue>
    fun getUnresolved(pageable: Pageable): Page<Issue>
    fun getUnresolvedByAccount(account: Account, pageable: Pageable): Page<Issue>
    fun getData(id: Long): IssueData?
    fun updateStatus(id: Long,status: PatchRequest<IssueStatus>): Issue?
}
