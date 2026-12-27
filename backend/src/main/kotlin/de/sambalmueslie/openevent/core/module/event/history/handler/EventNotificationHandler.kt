package de.sambalmueslie.openevent.core.module.event.history.handler


import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.history.HistoryCrudService
import de.sambalmueslie.openevent.core.module.event.history.api.HistoryEntryChangeRequest
import de.sambalmueslie.openevent.core.module.event.history.api.HistoryEntrySource
import de.sambalmueslie.openevent.core.module.event.history.api.HistoryEntryType
import de.sambalmueslie.openevent.core.platform.account.api.Account
import io.micronaut.context.annotation.Context
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Context
class EventNotificationHandler(
    eventService: EventCrudService,
    private val service: HistoryCrudService,
) : de.sambalmueslie.openevent.core.module.event.EventChangeListener {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventNotificationHandler::class.java)
        const val KEY_EVENT_CREATED = "event.create"
        const val KEY_EVENT_UPDATED = "event.update"
        const val KEY_EVENT_DELETED = "event.delete"
        const val KEY_EVENT_PUBLISHED = "event.publish"
        const val KEY_EVENT_UNPUBLISHED = "event.unpublish"
        const val KEY_EVENT_CANCELED = "event.canceled"
        const val KEY_EVENT_FEATURED = "event.featured"
        const val KEY_EVENT_UNFEATURED = "event.unfeatured"
        const val KEY_EVENT_TITLE = "event.title"
        const val KEY_EVENT_SHORT_TEXT = "event.short-text"
        const val KEY_EVENT_LONG_TEXT = "event.long-text"
        const val KEY_EVENT_TAGS = "event.tags"
        const val KEY_EVENT_TEXT = "event.text"
        const val KEY_EVENT_CATEGORY = "event.category"
        const val KEY_EVENT_AUDIENCE = "event.audience"
        const val KEY_EVENT_ANNOUNCEMENT_ADDED = "event.announcement.added"
        const val KEY_EVENT_ANNOUNCEMENT_REMOVED = "event.announcement.removed"
    }


    init {
        eventService.register(this)
    }

    override fun handleCreated(actor: Account, obj: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CREATED, KEY_EVENT_CREATED, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, obj, request)
    }

    override fun handleUpdated(actor: Account, obj: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_UPDATED, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, obj, request)
    }


    override fun statusChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_UPDATED, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun publishedChanged(actor: Account, event: Event) {
        val request = if (event.published) {
            HistoryEntryChangeRequest(
                HistoryEntryType.EVENT_CHANGED, KEY_EVENT_PUBLISHED, HistoryEntrySource.EVENT, ""
            )
        } else {
            HistoryEntryChangeRequest(
                HistoryEntryType.EVENT_CHANGED, KEY_EVENT_UNPUBLISHED, HistoryEntrySource.EVENT, ""
            )
        }
        service.create(actor, event, request)
    }

    override fun canceled(actor: Account, event: Event, reason: String) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_CANCELED, HistoryEntrySource.EVENT, reason
        )
        service.create(actor, event, request)
    }

    override fun featuredChanged(actor: Account, event: Event) {
        val request = if (event.featured) {
            HistoryEntryChangeRequest(
                HistoryEntryType.EVENT_CHANGED, KEY_EVENT_FEATURED, HistoryEntrySource.EVENT, ""
            )
        } else {
            HistoryEntryChangeRequest(
                HistoryEntryType.EVENT_CHANGED, KEY_EVENT_UNFEATURED, HistoryEntrySource.EVENT, ""
            )
        }
        service.create(actor, event, request)
    }

    override fun titleChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_TITLE, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun shortTextChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_SHORT_TEXT, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun longTextChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_LONG_TEXT, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }


    override fun tagsChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_TAGS, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun textChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_TEXT, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun categoryChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_CATEGORY, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun audienceChanged(actor: Account, event: Event) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_AUDIENCE, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun announcementAdded(actor: Account, event: Event, announcement: Announcement) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_ANNOUNCEMENT_ADDED, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

    override fun announcementRemoved(actor: Account, event: Event, announcement: Announcement) {
        val request = HistoryEntryChangeRequest(
            HistoryEntryType.EVENT_CHANGED, KEY_EVENT_ANNOUNCEMENT_REMOVED, HistoryEntrySource.EVENT, ""
        )
        service.create(actor, event, request)
    }

}
