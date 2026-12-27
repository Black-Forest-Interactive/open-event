package de.sambalmueslie.openevent.core.module.event.activity

import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.event.EventChangeListener
import de.sambalmueslie.openevent.core.module.event.EventCrudService
import de.sambalmueslie.openevent.core.module.event.api.Event
import de.sambalmueslie.openevent.core.module.event.api.EventStatus
import de.sambalmueslie.openevent.core.module.event.registration.RegistrationCrudService
import de.sambalmueslie.openevent.core.platform.account.api.Account
import de.sambalmueslie.openevent.core.platform.activity.ActivityCrudService
import de.sambalmueslie.openevent.core.platform.activity.ActivitySourceStorage
import de.sambalmueslie.openevent.core.platform.activity.ActivityTypeStorage
import de.sambalmueslie.openevent.core.platform.activity.api.Activity
import de.sambalmueslie.openevent.core.platform.activity.api.ActivityChangeRequest
import de.sambalmueslie.openevent.core.platform.activity.db.ActivitySubscriberRelationService
import de.sambalmueslie.openevent.core.platform.activity.handler.BaseActivityHandler
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

@Singleton
 class EventActivityHandler(
    private val eventService: EventCrudService,
    service: ActivityCrudService,
    typeStorage: ActivityTypeStorage,
    sourceStorage: ActivitySourceStorage,
    subscriberService: ActivitySubscriberRelationService,

    private val registrationService: RegistrationCrudService,
) : BaseActivityHandler(service, typeStorage, sourceStorage, subscriberService, logger), EventChangeListener {

    companion object {
        private val logger = LoggerFactory.getLogger(EventActivityHandler::class.java)
        val SOURCE = "event"
        private val TYPE_CREATED = "event.created"
        private val TYPE_CHANGED = "event.changed"
        private val TYPE_DELETED = "event.deleted"
        private val TYPE_PUBLISHED = "event.published"
        private val TYPE_CANCELED = "event.canceled"
        private val TYPE_FEATURED = "event.featured"
        private val TYPE_TITLE = "event.title"
        private val TYPE_SHORT_TEXT = "event.short-text"
        private val TYPE_LONG_TEXT = "event.long-text"
        private val TYPE_TAGS = "event.tags"
        private val TYPE_TEXT = "event.text"
        private val TYPE_CATEGORY = "event.category"
        private val TYPE_AUDIENCE = "event.audience"
        private val TYPE_ANNOUNCEMENT_ADDED = "event.announcement.added"
        private val TYPE_ANNOUNCEMENT_REMOVED = "event.announcement.removed"

        /** Changes the participants of an event are notified about. Everything else is only recorded. */
        private val PARTICIPANT_TYPES = setOf(
            TYPE_CHANGED, TYPE_CANCELED, TYPE_TITLE, TYPE_SHORT_TEXT, TYPE_LONG_TEXT, TYPE_TEXT, TYPE_TAGS,
            TYPE_CATEGORY, TYPE_AUDIENCE, TYPE_ANNOUNCEMENT_ADDED
        )
    }

    override fun getSourceKey(): String {
        return SOURCE
    }

    override fun getTypes(): Set<String> = setOf(
        TYPE_CREATED, TYPE_CHANGED, TYPE_DELETED, TYPE_PUBLISHED,
        TYPE_CANCELED, TYPE_FEATURED, TYPE_TITLE, TYPE_SHORT_TEXT,
        TYPE_LONG_TEXT, TYPE_TAGS, TYPE_TEXT, TYPE_CATEGORY,
        TYPE_AUDIENCE, TYPE_ANNOUNCEMENT_ADDED, TYPE_ANNOUNCEMENT_REMOVED
    )

    override fun registerListener() {
        eventService.register(this)
    }

    override fun handleCreated(actor: Account, obj: Event) {
        createActivity(actor, obj, TYPE_CREATED)
    }

    override fun handleUpdated(actor: Account, obj: Event) {
        createActivity(actor, obj, TYPE_CHANGED)
    }

    override fun handleDeleted(actor: Account, obj: Event) {
        createActivity(actor, obj, TYPE_DELETED)
    }

    override fun featuredChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_FEATURED)
    }

    override fun statusChanged(actor: Account, event: Event) {
        when (event.status) {
            EventStatus.CANCELED -> createActivity(actor, event, TYPE_CANCELED)
            // set by a job once the event is over, no news for anyone
            EventStatus.ENDED -> return
            else -> createActivity(actor, event, TYPE_CHANGED)
        }
    }

    override fun publishedChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_PUBLISHED)
    }

    override fun canceled(actor: Account, event: Event, reason: String) {
        createActivity(actor, event, TYPE_CANCELED)
    }

    override fun titleChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_TITLE)
    }

    override fun shortTextChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_SHORT_TEXT)
    }

    override fun longTextChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_LONG_TEXT)
    }

    override fun tagsChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_TAGS)
    }

    override fun textChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_TEXT)
    }

    override fun categoryChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_CATEGORY)
    }

    override fun audienceChanged(actor: Account, event: Event) {
        createActivity(actor, event, TYPE_AUDIENCE)
    }

    override fun announcementAdded(actor: Account, event: Event, announcement: Announcement) {
        createActivity(actor, event, TYPE_ANNOUNCEMENT_ADDED)
    }

    override fun announcementRemoved(actor: Account, event: Event, announcement: Announcement) {
        createActivity(actor, event, TYPE_ANNOUNCEMENT_REMOVED)
    }

    private fun createActivity(actor: Account, event: Event, type: String) {
        val request = ActivityChangeRequest(event.title, event.id)
        val activity = create(actor, request, type) ?: return
        if (type in PARTICIPANT_TYPES) notify(actor, activity, getParticipants(event))
    }

    private fun getParticipants(event: Event): Set<Long> {
        val registration = registrationService.findByEvent(event) ?: return emptySet()
        return registrationService.getParticipants(registration.id).map { it.author.id }.toSet()
    }
}
