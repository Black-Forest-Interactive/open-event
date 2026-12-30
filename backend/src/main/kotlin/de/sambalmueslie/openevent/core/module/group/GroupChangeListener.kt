package de.sambalmueslie.openevent.core.module.group

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement
import de.sambalmueslie.openevent.core.module.group.api.Group
import de.sambalmueslie.openevent.core.platform.account.api.Account

interface GroupChangeListener : BusinessObjectChangeListener<Long, Group> {
    fun handleDeleting(actor: Account, group: Group) {
        // intentionally left empty
    }

    fun handleSchedulesChanged(group: Group) {
        // intentionally left empty
    }

    fun handleSiteChanged(group: Group) {
        // intentionally left empty
    }

    fun announcementAdded(actor: Account, group: Group, announcement: Announcement) {
        // intentionally left empty
    }

    fun announcementRemoved(actor: Account, group: Group, announcement: Announcement) {
        // intentionally left empty
    }
}