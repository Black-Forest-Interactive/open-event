package de.sambalmueslie.openevent.core.group

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.account.api.Account
import de.sambalmueslie.openevent.core.announcement.api.Announcement
import de.sambalmueslie.openevent.core.group.api.Group

interface GroupChangeListener : BusinessObjectChangeListener<Long, Group> {
    fun handleSchedulesChanged(group: Group) {
        // intentionally left empty
    }

    fun announcementAdded(actor: Account, group: Group, announcement: Announcement) {
        // intentionally left empty
    }

    fun announcementRemoved(actor: Account, group: Group, announcement: Announcement) {
        // intentionally left empty
    }
}