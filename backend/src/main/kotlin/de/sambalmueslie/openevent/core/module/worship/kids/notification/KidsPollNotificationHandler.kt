package de.sambalmueslie.openevent.core.module.worship.kids.notification

import de.sambalmueslie.openevent.core.base.appointment.api.Appointment
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.worship.kids.KidsLinkService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class KidsPollNotificationHandler(
    private val accountService: AccountCrudService,
    private val linkService: KidsLinkService,
    private val settingsService: SettingsService,
    private val service: NotificationService,
) : NotificationHandler {

    companion object {
        const val KEY_POLL_STARTED = "kids.poll.started"
        const val KEY_POLL_ASKED = "kids.poll.asked"
        private val dayFormatter = DateTimeFormatter.ofPattern("EEE, d. MMM yyyy", Locale.GERMAN)
    }

    override fun getName(): String = KidsPollNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_POLL_STARTED, "Kids poll started", ""),
            NotificationTypeChangeRequest(KEY_POLL_ASKED, "Kids poll answers missing", ""),
        )
    }

    fun handleStarted(actor: Account, group: Group, kidsGroup: KidsGroup, appointments: List<Appointment>, accountIds: Set<Long>) {
        send(KEY_POLL_STARTED, actor, group, kidsGroup, appointments, accountIds)
    }

    fun handleAsked(actor: Account, group: Group, kidsGroup: KidsGroup, appointments: List<Appointment>, accountIds: Set<Long>) {
        send(KEY_POLL_ASKED, actor, group, kidsGroup, appointments, accountIds)
    }

    private fun send(key: String, actor: Account, group: Group, kidsGroup: KidsGroup, appointments: List<Appointment>, accountIds: Set<Long>) {
        val recipients = accountIds.filter { it != actor.id }.mapNotNull { accountService.get(it) }.map { accountService.getInfo(it) }
        if (recipients.isEmpty() || appointments.isEmpty()) return
        val dates = appointments.map { it.start.toLocalDate() }.sorted()
        val respondUntil = appointments.mapNotNull { it.respondUntil }.minOrNull()
        val content = KidsPollContent(
            group,
            accountService.getInfo(actor).getTitle(),
            format(dates.first()),
            format(dates.last()),
            appointments.size,
            respondUntil?.let { format(it) } ?: "",
            getLink(group)
        )
        val links = linkService.getLinks(kidsGroup)
        recipients.forEachWithTryCatch { service.processPersonal(NotificationEvent(key, actor, content.copy(link = links[it.id] ?: content.link)), it) }
    }

    private fun format(date: LocalDate): String = date.format(dayFormatter)

    private fun getLink(group: Group): String {
        val url = settingsService.getPortalUrl()
        if (url.isBlank()) return ""
        return UriBuilder.of(url).path("kids").path("poll").path(group.id.toString()).toString()
    }
}
