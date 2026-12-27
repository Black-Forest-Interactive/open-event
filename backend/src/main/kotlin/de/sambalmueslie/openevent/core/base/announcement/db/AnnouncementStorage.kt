package de.sambalmueslie.openevent.core.base.announcement.db

import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.base.announcement.api.AnnouncementChangeRequest

interface AnnouncementStorage : Storage<Long, Announcement, AnnouncementChangeRequest> {
}
