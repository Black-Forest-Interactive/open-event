package de.sambalmueslie.openevent.core.module.group.notification

import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.group.api.Group

data class GroupAnnouncementContent(val group: Group, val announcement: Announcement)
