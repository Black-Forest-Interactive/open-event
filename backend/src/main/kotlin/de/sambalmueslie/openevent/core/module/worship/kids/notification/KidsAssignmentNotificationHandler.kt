package de.sambalmueslie.openevent.core.module.worship.kids.notification

import de.sambalmueslie.openevent.core.base.responsibility.ResponsibilityCrudService
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.module.site.room.RoomCrudService
import de.sambalmueslie.openevent.core.module.worship.kids.KidsLinkService
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsAssignment
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsDay
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsGroup
import de.sambalmueslie.openevent.core.module.worship.kids.api.KidsService
import de.sambalmueslie.openevent.core.platform.account.AccountCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import de.sambalmueslie.openevent.infrastructure.settings.SettingsService
import io.micronaut.http.uri.UriBuilder
import jakarta.inject.Singleton
import java.time.format.DateTimeFormatter
import java.util.Locale

@Singleton
class KidsAssignmentNotificationHandler(
    private val linkService: KidsLinkService,
    private val responsibilityService: ResponsibilityCrudService,
    private val roomService: RoomCrudService,
    private val accountService: AccountCrudService,
    private val settingsService: SettingsService,
    private val service: NotificationService,
) : NotificationHandler {

    companion object {
        const val KEY_ASSIGNMENT_NOTIFIED = "kids.assignment.notified"
        const val KEY_ASSIGNMENT_REMINDER = "kids.assignment.reminder"
        private val dateFormatter = DateTimeFormatter.ofPattern("EEE, d. MMM yyyy, HH:mm", Locale.GERMAN)
        private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }

    override fun getName(): String = KidsAssignmentNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_ASSIGNMENT_NOTIFIED, "Kids assignment", ""),
            NotificationTypeChangeRequest(KEY_ASSIGNMENT_REMINDER, "Kids assignment reminder", ""),
        )
    }

    fun handleNotified(actor: Account, group: Group, kidsGroup: KidsGroup, entries: List<KidsAssignmentEntry>) {
        send(KEY_ASSIGNMENT_NOTIFIED, actor, group, kidsGroup, entries)
    }

    fun handleReminded(actor: Account, group: Group, kidsGroup: KidsGroup, entries: List<KidsAssignmentEntry>) {
        send(KEY_ASSIGNMENT_REMINDER, actor, group, kidsGroup, entries)
    }

    private fun send(key: String, actor: Account, group: Group, kidsGroup: KidsGroup, entries: List<KidsAssignmentEntry>) {
        if (entries.isEmpty()) return
        val tasks = responsibilityService.getByIds(entries.mapNotNull { it.assignment.responsibilityId }.toSet()).associate { it.id to it.name }
        val room = kidsGroup.roomId?.let { roomService.get(it) }
        val place = listOfNotNull(room?.name, room?.label).filter { it.isNotBlank() }.joinToString(", ")
        val name = accountService.getInfo(actor).getTitle()
        val links = linkService.getLinks(kidsGroup)
        entries.groupBy { it.assignment.accountId }.forEach { (accountId, own) ->
            val recipient = accountId?.let { accountService.get(it) }?.let { accountService.getInfo(it) } ?: return@forEach
            val content = KidsAssignmentContent(group, name, place, own.map { toContent(it, tasks) }, links[accountId] ?: getLink(group))
            service.processPersonal(NotificationEvent(key, actor, content), recipient)
        }
    }

    private fun toContent(entry: KidsAssignmentEntry, tasks: Map<Long, String>): KidsAssignmentContentEntry {
        val (assignment, value, day) = entry
        val date = "${value.appointment.start.format(dateFormatter)} – ${value.appointment.finish.format(timeFormatter)}"
        return KidsAssignmentContentEntry(date, tasks[assignment.responsibilityId] ?: "", day.theme)
    }

    private fun getLink(group: Group): String {
        val url = settingsService.getPortalUrl()
        if (url.isBlank()) return ""
        return UriBuilder.of(url).path("kids").path("details").path(group.id.toString()).toString()
    }
}

data class KidsAssignmentEntry(
    val assignment: KidsAssignment,
    val service: KidsService,
    val day: KidsDay,
)
