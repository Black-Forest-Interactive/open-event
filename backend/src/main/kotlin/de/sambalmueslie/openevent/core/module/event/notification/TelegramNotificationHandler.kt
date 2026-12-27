package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.config.TelegramConfig
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.event.EventChangeListener
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.EventModule
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.module.ModuleService
import de.sambalmueslie.openevent.infrastructure.telegram.TelegramClient
import de.sambalmueslie.openevent.infrastructure.telegram.TelegramSendMessageRequest
import io.micronaut.context.annotation.Context
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Context
class TelegramNotificationHandler(
    eventService: EventCrudService,
    private val telegramClient: TelegramClient,
    private val telegramConfig: TelegramConfig,
    private val moduleService: ModuleService,
) : EventChangeListener {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(TelegramNotificationHandler::class.java)
    }

    init {
        eventService.register(this)
    }

    override fun handleCreated(actor: Account, obj: Event) {
        send("🆕 Neue Veranstaltung: ${obj.title}\n📅 ${obj.format()}")
    }

    override fun handleUpdated(actor: Account, obj: Event) {
        send("✏️ Veranstaltung geändert: ${obj.title}")
    }

    override fun handleDeleted(actor: Account, obj: Event) {
        send("🗑️ Veranstaltung gelöscht: ${obj.title}")
    }

    override fun publishedChanged(actor: Account, event: Event) {
        if (event.published) {
            send("📢 Veranstaltung veröffentlicht: ${event.title}")
        }
    }

    override fun canceled(actor: Account, event: Event, reason: String) {
        send("❌ Veranstaltung abgesagt: ${event.title}\nGrund: $reason")
    }

    override fun statusChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun featuredChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun titleChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun shortTextChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun longTextChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun tagsChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun textChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun categoryChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun audienceChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun announcementAdded(actor: Account, event: Event, announcement: Announcement) {
        // intentionally left empty
    }

    override fun announcementRemoved(actor: Account, event: Event, announcement: Announcement) {
        // intentionally left empty
    }

    private fun send(text: String) {
        if (!telegramConfig.enabled || !moduleService.isEnabled(EventModule.KEY)) return
        try {
            telegramClient.sendMessage(telegramConfig.botToken, TelegramSendMessageRequest(telegramConfig.chatId, text))
        } catch (e: Exception) {
            logger.error("Failed to send telegram message", e)
        }
    }

}
