package de.sambalmueslie.openevent.gateway.portal.notice

import de.sambalmueslie.openevent.core.module.notice.NoticeAccessService
import de.sambalmueslie.openevent.core.module.notice.NoticeMailService
import de.sambalmueslie.openevent.core.module.notice.NoticeService
import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.module.notice.api.NoticeChangeRequest
import de.sambalmueslie.openevent.core.module.notice.api.NoticeReport
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountStatus
import de.sambalmueslie.openevent.error.IllegalAccessException
import de.sambalmueslie.openevent.infrastructure.audit.AuditService
import de.sambalmueslie.openevent.infrastructure.audit.api.AuditAction
import io.micronaut.security.authentication.Authentication
import jakarta.inject.Singleton

@Singleton
class NoticeGuardService(
    private val service: NoticeService,
    private val accessService: NoticeAccessService,
    private val mailService: NoticeMailService,
    private val accountService: AccountCrudService,
    audit: AuditService,
) {

    private val logger = audit.getLogger("APP Notice API")

    fun getAll(auth: Authentication): List<NoticeInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        val siteIds = accessService.getSites().map { it.id }.toSet()
        return getInfos(account, service.getPublished().filter { it.siteId in siteIds })
    }

    fun getOwn(auth: Authentication): List<NoticeInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        return getInfos(account, service.getOwn(account))
    }

    fun getAccess(auth: Authentication): NoticeAccessInfo? {
        val account = accountService.get(auth) ?: return null
        val siteIds = accessService.getManagedSiteIds(account)
        val open = if (siteIds.isEmpty()) 0 else (service.getRequested() + service.getReported().keys).count { it.siteId in siteIds }
        return NoticeAccessInfo(siteIds.isNotEmpty(), canContact(account), open, accessService.getSites().map { NoticeSiteInfo(it.id, it.name) })
    }

    fun getRequests(auth: Authentication): List<NoticeInfo> {
        val account = accountService.get(auth) ?: return emptyList()
        val siteIds = accessService.getManagedSiteIds(account)
        if (siteIds.isEmpty()) return emptyList()
        val reported = service.getReported().filterKeys { it.siteId in siteIds }
        return getInfos(account, reported.keys + service.getRequested().filter { it.siteId in siteIds }, reported.mapKeys { it.key.id }, true)
    }

    fun get(auth: Authentication, id: Long): NoticeInfo? = withVisible(auth, id) { account, notice -> getInfo(account, notice) }

    fun create(auth: Authentication, request: NoticeChangeRequest): NoticeInfo? {
        val account = accountService.get(auth) ?: return null
        return getInfo(account, logger.traceCreate(auth, request) { service.create(account, request) })
    }

    fun update(auth: Authentication, id: Long, request: NoticeChangeRequest): NoticeInfo? =
        withOwn(auth, id) { account, notice -> getInfo(account, logger.traceUpdate(auth, request) { service.update(account, notice, request) }) }

    fun delete(auth: Authentication, id: Long): NoticeInfo? =
        withOwn(auth, id) { account, notice -> logger.traceDelete(auth) { service.delete(notice) }?.let { getInfo(account, it) } }

    fun setDone(auth: Authentication, id: Long, done: Boolean): NoticeInfo? =
        withOwn(auth, id) { account, notice -> trace(auth, account, notice, AuditAction.NOTICE_DONE_CHANGED) { service.setDone(notice, done) } }

    fun confirm(auth: Authentication, id: Long): NoticeInfo? =
        withManaged(auth, id) { account, notice -> trace(auth, account, notice, AuditAction.NOTICE_CONFIRMED) { service.publish(account, notice) } }

    fun reject(auth: Authentication, id: Long, reason: String): NoticeInfo? =
        withManaged(auth, id) { account, notice -> trace(auth, account, notice, AuditAction.NOTICE_REJECTED) { service.reject(account, notice, reason) } }

    fun dismissReports(auth: Authentication, id: Long): NoticeInfo? =
        withManaged(auth, id) { account, notice -> trace(auth, account, notice, AuditAction.NOTICE_REPORTS_DISMISSED) { service.dismissReports(notice) } }

    fun report(auth: Authentication, id: Long, reason: String): NoticeInfo? =
        withVisible(auth, id) { account, notice -> trace(auth, account, notice, AuditAction.NOTICE_REPORTED) { service.report(account, notice, reason) } }

    fun sendMessage(auth: Authentication, id: Long, message: String): NoticeInfo? =
        withVisible(auth, id) { account, notice ->
            if (!canContact(account)) throw IllegalAccessException("You are not allowed to contact the author of notice $id")
            trace(auth, account, notice, AuditAction.NOTICE_MESSAGE_SENT) { notice.also { mailService.send(account, it, message) } }
        }

    private fun isManager(account: Account, notice: Notice) = notice.siteId in accessService.getManagedSiteIds(account)

    private fun canContact(account: Account) = account.confirmed != null

    private fun trace(auth: Authentication, account: Account, notice: Notice, action: AuditAction, change: () -> Notice): NoticeInfo? =
        logger.traceAction(auth, action, notice.id.toString()) { change() }?.let { getInfo(account, it) }

    private fun <T> withVisible(auth: Authentication, id: Long, action: (Account, Notice) -> T?): T? {
        val account = accountService.get(auth) ?: return null
        val notice = service.get(id) ?: return null
        val own = notice.accountId == account.id
        val visible = own || isManager(account, notice) || (service.isVisible(notice) && accessService.getActiveSite(notice.siteId) != null && isActive(accountService.get(notice.accountId)))
        return if (visible) action(account, notice) else null
    }

    private fun <T> withOwn(auth: Authentication, id: Long, action: (Account, Notice) -> T?): T? {
        val account = accountService.get(auth) ?: return null
        val notice = service.get(id)?.takeIf { it.accountId == account.id } ?: return null
        return action(account, notice)
    }

    private fun <T> withManaged(auth: Authentication, id: Long, action: (Account, Notice) -> T?): T? {
        val account = accountService.get(auth) ?: return null
        val notice = service.get(id) ?: return null
        if (!isManager(account, notice)) throw IllegalAccessException("You are not allowed to manage notice $id")
        return action(account, notice)
    }

    private fun getInfo(account: Account, notice: Notice): NoticeInfo? = getInfos(account, listOf(notice), all = true).firstOrNull()

    private fun getInfos(account: Account, notices: Collection<Notice>, reports: Map<Long, List<NoticeReport>> = emptyMap(), all: Boolean = false): List<NoticeInfo> {
        val authors = notices.map { it.accountId }.toSet().mapNotNull { accountService.get(it) }.associateBy { it.id }
        val siteNames = accessService.getNames(notices.map { it.siteId }.toSet())
        return notices.filter { all || it.accountId == account.id || isActive(authors[it.accountId]) }.map { notice ->
            val own = notice.accountId == account.id
            NoticeInfo.create(notice, siteNames[notice.siteId] ?: "", own, authors[notice.accountId]?.let { getAuthor(it) }, own || canContact(account), reports[notice.id].orEmpty().map { getReport(it) })
        }
    }

    private fun isActive(author: Account?) = author != null && author.status != AccountStatus.DISABLED

    private fun getAuthor(author: Account) = NoticeAuthorInfo(accountService.getInfo(author).getTitle(), author.iconUrl, author.registrationDate.year)

    private fun getReport(report: NoticeReport): NoticeReportInfo {
        val name = accountService.get(report.accountId)?.let { accountService.getInfo(it).getTitle() } ?: ""
        return NoticeReportInfo(name, report.reason, report.created)
    }

}
