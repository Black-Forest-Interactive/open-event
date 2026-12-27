package de.sambalmueslie.openevent.core.module.event.notification


import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.event.EventChangeListener
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.account.api.AccountInfo
import de.sambalmueslie.openevent.core.platform.notification.NotificationEvent
import de.sambalmueslie.openevent.core.platform.notification.NotificationService
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest
import de.sambalmueslie.openevent.core.platform.notification.handler.NotificationHandler
import jakarta.inject.Singleton
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@Singleton
class EventNotificationHandler(
    eventService: EventCrudService,
    private val registrationService: RegistrationCrudService,
    private val service: NotificationService,
) : NotificationHandler, EventChangeListener {

    companion object {
        private val logger: Logger = LoggerFactory.getLogger(EventNotificationHandler::class.java)
        const val KEY_EVENT_CREATED = "event.create"
        const val KEY_EVENT_UPDATED = "event.update"
        const val KEY_EVENT_DELETED = "event.delete"
        const val KEY_EVENT_PUBLISHED = "event.publish"
        const val KEY_EVENT_UNPUBLISHED = "event.unpublish"
        const val KEY_EVENT_FEATURED = "event.featured"
        const val KEY_EVENT_UNFEATURED = "event.unfeatured"
        const val KEY_EVENT_CANCELED = "event.canceled"
        const val KEY_EVENT_ANNOUNCEMENT_ADDED = "event.announcement.added"
        const val KEY_EVENT_ANNOUNCEMENT_REMOVED = "event.announcement.removed"
    }

    override fun getName(): String = EventNotificationHandler::class.java.simpleName

    override fun getTypes(): Set<NotificationTypeChangeRequest> {
        return setOf(
            NotificationTypeChangeRequest(KEY_EVENT_CREATED, "Event created", ""),
            NotificationTypeChangeRequest(KEY_EVENT_UPDATED, "Event changed", ""),
            NotificationTypeChangeRequest(KEY_EVENT_DELETED, "Event deleted", ""),
            NotificationTypeChangeRequest(KEY_EVENT_PUBLISHED, "Event published", ""),
            NotificationTypeChangeRequest(KEY_EVENT_UNPUBLISHED, "Event unpublished", ""),
            NotificationTypeChangeRequest(KEY_EVENT_FEATURED, "Event featured", ""),
            NotificationTypeChangeRequest(KEY_EVENT_UNFEATURED, "Event unfeatured", ""),
            NotificationTypeChangeRequest(KEY_EVENT_CANCELED, "Event canceled", ""),
            NotificationTypeChangeRequest(KEY_EVENT_ANNOUNCEMENT_ADDED, "Event announcement added", ""),
            NotificationTypeChangeRequest(KEY_EVENT_ANNOUNCEMENT_REMOVED, "Event announcement removed", "")
        )
    }

    init {
        eventService.register(this)
    }

    override fun handleCreated(actor: Account, obj: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_CREATED, actor, obj),
            getRecipients(actor, obj)
        )
    }

    override fun handleUpdated(actor: Account, obj: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, obj),
            getRecipients(actor, obj)
        )
    }

    override fun handleDeleted(actor: Account, obj: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_DELETED, actor, obj),
            getRecipients(actor, obj)
        )
    }

    override fun statusChanged(actor: Account, event: Event) {
        // intentionally left empty
    }

    override fun canceled(actor: Account, event: Event, reason: String) {
        service.process(
            NotificationEvent(KEY_EVENT_CANCELED, actor, EventCancelContent(event, reason)),
            getRecipients(actor, event)
        )
    }

    override fun publishedChanged(actor: Account, event: Event) {
        if (event.published) {
            service.process(
                NotificationEvent(
                    KEY_EVENT_PUBLISHED,
                    actor,
                    event
                ), getRecipients(actor, event)
            )
        } else {
            service.process(
                NotificationEvent(
                    KEY_EVENT_UNPUBLISHED,
                    actor,
                    event
                ), getRecipients(actor, event)
            )
        }
    }

    override fun featuredChanged(actor: Account, event: Event) {
        if (event.featured) {
            service.process(
                NotificationEvent(
                    KEY_EVENT_FEATURED,
                    actor,
                    event
                ), getRecipients(actor, event)
            )
        } else {
            service.process(
                NotificationEvent(
                    KEY_EVENT_UNFEATURED,
                    actor,
                    event
                ), getRecipients(actor, event)
            )
        }
    }

    override fun titleChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun shortTextChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun longTextChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun tagsChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun textChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun categoryChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun audienceChanged(actor: Account, event: Event) {
        service.process(
            NotificationEvent(KEY_EVENT_UPDATED, actor, event),
            getRecipients(actor, event)
        )
    }

    override fun announcementAdded(actor: Account, event: Event, announcement: Announcement) {
        service.process(
            NotificationEvent(KEY_EVENT_ANNOUNCEMENT_ADDED, actor, EventAnnouncementContent(event, announcement)),
            getRecipients(actor, event)
        )
    }

    override fun announcementRemoved(actor: Account, event: Event, announcement: Announcement) {
        service.process(
            NotificationEvent(KEY_EVENT_ANNOUNCEMENT_REMOVED, actor, EventAnnouncementContent(event, announcement)),
            getRecipients(actor, event)
        )
    }

    private fun getRecipients(actor: Account, event: Event): Set<AccountInfo> {
        val recipients = mutableSetOf<AccountInfo>()
        val changeByOwner = actor.id == event.owner.id
        if (!changeByOwner) {
            recipients.add(event.owner)
        }
        val registration = registrationService.findByEvent(event)
        if (registration != null) {
            val participants = registrationService.getParticipants(registration.id)
            participants.forEach { recipients.add(it.author) }
        }
        return recipients
    }

}
