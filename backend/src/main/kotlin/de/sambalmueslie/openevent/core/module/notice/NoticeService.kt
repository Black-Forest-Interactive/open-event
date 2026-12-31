package de.sambalmueslie.openevent.core.module.notice

import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.module.notice.api.NoticeChangeRequest
import de.sambalmueslie.openevent.core.module.notice.api.NoticeReport
import de.sambalmueslie.openevent.core.module.notice.api.NoticeStatus
import de.sambalmueslie.openevent.core.module.notice.db.NoticeData
import de.sambalmueslie.openevent.core.module.notice.db.NoticeReportRelation
import de.sambalmueslie.openevent.core.module.notice.db.NoticeReportRelationRepository
import de.sambalmueslie.openevent.core.module.notice.db.NoticeRepository
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.error.InvalidRequestException
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.time.TimeProvider
import jakarta.inject.Singleton
import jakarta.transaction.Transactional

@Singleton
open class NoticeService(
    private val repository: NoticeRepository,
    private val reportRepository: NoticeReportRelationRepository,
    private val accessService: NoticeAccessService,
    private val listeners: List<NoticeEventListener>,
    private val timeProvider: TimeProvider,
) {

    companion object {
        const val DAYS_VISIBLE = 30L
        private const val MAX_TITLE_LENGTH = 50
        private const val MAX_DESCRIPTION_LENGTH = 2000
        private const val MAX_LENGTH = 255
        private const val MAX_PRICE = 1_000_000
    }

    fun get(id: Long): Notice? {
        return repository.findById(id)?.convert()
    }

    fun getPublished(): List<Notice> {
        return repository.findByStatusAndExpiresAfterOrderByPublishedDesc(NoticeStatus.PUBLISHED, timeProvider.now()).map { it.convert() }
    }

    fun getOwn(account: Account): List<Notice> {
        return repository.findByAccountIdOrderByIdDesc(account.id).map { it.convert() }
    }

    fun getRequested(): List<Notice> {
        return repository.findByStatusOrderById(NoticeStatus.REQUESTED).map { it.convert() }
    }

    fun getReported(): Map<Notice, List<NoticeReport>> {
        val reports = reportRepository.findAll().map { it.convert() }.groupBy { it.noticeId }
        if (reports.isEmpty()) return emptyMap()
        return repository.findByIdIn(reports.keys).map { it.convert() }.filter { isVisible(it) }.sortedBy { it.id }.associateWith { reports.getValue(it.id) }
    }

    fun isVisible(notice: Notice): Boolean {
        return notice.status == NoticeStatus.PUBLISHED && isRunning(notice)
    }

    fun create(actor: Account, request: NoticeChangeRequest): Notice {
        val value = normalize(request)
        val data = NoticeData(
            0, actor.id, value.siteId, value.kind, value.category, value.title, value.description, value.priceType, value.price, value.place, value.phone,
            NoticeStatus.REQUESTED, "", null, null, timeProvider.now()
        )
        return requested(actor, repository.save(data).convert())
    }

    @Transactional
    open fun update(actor: Account, notice: Notice, request: NoticeChangeRequest): Notice {
        val value = normalize(request)
        reportRepository.deleteByNoticeId(notice.id)
        val result = change(notice, NoticeStatus.entries.toSet()) {
            it.copy(
                siteId = value.siteId, kind = value.kind, category = value.category, title = value.title, description = value.description, priceType = value.priceType, price = value.price,
                place = value.place, phone = value.phone, status = NoticeStatus.REQUESTED, reason = "", published = null, expires = null
            )
        }
        return if (notice.status == NoticeStatus.REQUESTED && notice.siteId == result.siteId) result else requested(actor, result)
    }

    fun delete(notice: Notice): Notice {
        repository.deleteById(notice.id)
        return notice
    }

    fun publish(actor: Account, notice: Notice): Notice {
        val now = timeProvider.now()
        val result = change(notice, setOf(NoticeStatus.REQUESTED)) { it.copy(status = NoticeStatus.PUBLISHED, reason = "", published = now, expires = now.plusDays(DAYS_VISIBLE)) }
        notify(actor, result, NoticeEvent.PUBLISHED, setOf(result.accountId))
        return result
    }

    @Transactional
    open fun reject(actor: Account, notice: Notice, reason: String): Notice {
        val value = checkReason(reason)
        reportRepository.deleteByNoticeId(notice.id)
        val result = change(notice, setOf(NoticeStatus.REQUESTED, NoticeStatus.PUBLISHED)) { it.copy(status = NoticeStatus.REJECTED, reason = value) }
        notify(actor, result, NoticeEvent.REJECTED, setOf(result.accountId), value)
        return result
    }

    fun setDone(notice: Notice, done: Boolean): Notice {
        if (!isRunning(notice)) throw InvalidRequestException("Notice ${notice.id} is no longer running")
        val (from, to) = if (done) Pair(NoticeStatus.PUBLISHED, NoticeStatus.DONE) else Pair(NoticeStatus.DONE, NoticeStatus.PUBLISHED)
        return change(notice, setOf(from)) { it.copy(status = to) }
    }

    fun report(actor: Account, notice: Notice, reason: String): Notice {
        val value = checkReason(reason)
        if (notice.accountId == actor.id) throw InvalidRequestException("You cannot report your own notice")
        if (reportRepository.existsByNoticeIdAndAccountId(notice.id, actor.id)) return notice
        reportRepository.save(NoticeReportRelation(notice.id, actor.id, value, timeProvider.now()))
        notify(actor, notice, NoticeEvent.REPORTED, getManagerIds(notice), value)
        return notice
    }

    fun dismissReports(notice: Notice): Notice {
        reportRepository.deleteByNoticeId(notice.id)
        return notice
    }

    fun expireOverdue(actor: Account) {
        repository.findByStatusAndExpiresLessThanEquals(NoticeStatus.PUBLISHED, timeProvider.now()).map { it.convert() }.forEachWithTryCatch { notice ->
            val result = change(notice, setOf(NoticeStatus.PUBLISHED)) { it.copy(status = NoticeStatus.EXPIRED) }
            reportRepository.deleteByNoticeId(notice.id)
            notify(actor, result, NoticeEvent.EXPIRED, setOf(result.accountId))
        }
    }

    private fun requested(actor: Account, notice: Notice): Notice {
        notify(actor, notice, NoticeEvent.REQUESTED, getManagerIds(notice))
        return notice
    }

    private fun getManagerIds(notice: Notice) = accessService.getManagers(notice.siteId).map { it.id }.toSet()

    private fun notify(actor: Account, notice: Notice, event: NoticeEvent, recipientIds: Set<Long>, reason: String = "") {
        listeners.forEachWithTryCatch { it.handle(actor, notice, event, recipientIds - actor.id, reason) }
    }

    private fun isRunning(notice: Notice) = notice.expires?.isAfter(timeProvider.now()) == true

    private fun change(notice: Notice, allowed: Set<NoticeStatus>, update: (NoticeData) -> NoticeData): Notice {
        val data = repository.findById(notice.id) ?: throw InvalidRequestException("Cannot find notice ${notice.id}")
        if (data.status !in allowed) throw InvalidRequestException("Notice ${notice.id} is already ${data.status}")
        return repository.update(update(data).copy(updated = timeProvider.now())).convert()
    }

    private fun checkReason(reason: String): String {
        val value = reason.trim()
        if (value.isEmpty()) throw InvalidRequestException("Reason cannot be blank")
        if (value.length > MAX_LENGTH) throw InvalidRequestException("Reason is too long")
        return value
    }

    private fun normalize(request: NoticeChangeRequest): NoticeChangeRequest {
        val price = request.price?.takeIf { request.priceType?.amountRequired == true }
        val result = request.copy(title = request.title.trim(), description = request.description.trim(), price = price, place = request.place.trim(), phone = request.phone.trim())
        if (accessService.getActiveSite(result.siteId) == null) throw InvalidRequestException("Cannot find active site ${result.siteId}")
        if (result.title.isEmpty()) throw InvalidRequestException("Title cannot be blank")
        if (result.title.length > MAX_TITLE_LENGTH) throw InvalidRequestException("Title is too long")
        if (result.description.isEmpty()) throw InvalidRequestException("Description cannot be blank")
        if (result.description.length > MAX_DESCRIPTION_LENGTH) throw InvalidRequestException("Description is too long")
        if (result.place.length > MAX_LENGTH || result.phone.length > MAX_LENGTH) throw InvalidRequestException("Text is too long")
        if (result.priceType?.amountRequired == true && result.price !in 1..MAX_PRICE) throw InvalidRequestException("Price must be between 1 and $MAX_PRICE")
        return result
    }

}
