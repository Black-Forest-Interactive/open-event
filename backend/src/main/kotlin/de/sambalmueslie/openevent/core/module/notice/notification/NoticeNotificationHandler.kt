package de.sambalmueslie.openevent.core.module.notice.notification

import de.sambalmueslie.openevent.core.module.notice.NoticeEvent
import de.sambalmueslie.openevent.core.module.notice.NoticeEventListener
import de.sambalmueslie.openevent.core.module.notice.api.Notice
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import de.sambalmueslie.openevent.forEachWithTryCatch
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class NoticeNotificationHandler(
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
    private val service: NotificationService,
) : NotificationHandler, NoticeEventListener {

    companion object {
        private val dayFormatter = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN)
        private val MANAGER_EVENTS = setOf(NoticeEvent.REQUESTED, NoticeEvent.REPORTED)
    }

    override fun getName(): String = NoticeNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return NoticeEvent.entries.map { NotificationTypeChangeRequest(it.key, "Notice ${it.name.lowercase()}", "") }.toSet()
    }

    override fun handle(actor: Account, notice: Notice, event: NoticeEvent, recipientIds: Set<Long>, reason: String) {
        val author = accountService.get(notice.accountId)?.let { accountService.getInfo(it).getTitle() } ?: ""
        val expires = notice.expires?.format(dayFormatter) ?: ""
        recipientIds.mapNotNull { accountService.get(it) }.map { accountService.getInfo(it) }.forEachWithTryCatch {
            val content = NoticeContent(notice, it.getTitle(), author, reason, expires, getLink(event))
            service.processPersonal(NotificationEvent(event.key, actor, content), it)
        }
    }

    private fun getLink(event: NoticeEvent): String {
        val url = settingsService.getPortalUrl()
        if (url.isBlank()) return ""
        return UriBuilder.of(url).path("notice").path(if (event in MANAGER_EVENTS) "requests" else "own").toString()
    }

}
