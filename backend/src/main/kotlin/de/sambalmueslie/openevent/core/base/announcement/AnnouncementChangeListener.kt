package de.sambalmueslie.openevent.core.base.announcement

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.base.announcement.api.Announcement

interface AnnouncementChangeListener : BusinessObjectChangeListener<Long, Announcement>
