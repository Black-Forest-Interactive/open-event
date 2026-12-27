package de.sambalmueslie.openevent.core.module.event.notification

import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.event.api.Event

data class AnnouncementNotificationContent(
    val event: Event,
    val announcement: Announcement
)
