package de.sambalmueslie.openevent.core.notification.handler

import de.sambalmueslie.openevent.core.announcement.api.Announcement
import de.sambalmueslie.openevent.core.group.api.Group

data class GroupAnnouncementContent(val group: Group, val announcement: Announcement)
