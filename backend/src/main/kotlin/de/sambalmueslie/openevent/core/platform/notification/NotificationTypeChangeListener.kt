package de.sambalmueslie.openevent.core.platform.notification

import de.sambalmueslie.openevent.common.BusinessObjectChangeListener
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationType

interface NotificationTypeChangeListener : BusinessObjectChangeListener<Long, NotificationType>
