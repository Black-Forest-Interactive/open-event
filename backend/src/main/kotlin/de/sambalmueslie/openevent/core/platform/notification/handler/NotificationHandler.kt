package de.sambalmueslie.openevent.core.platform.notification.handler

import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest

interface NotificationHandler {
    fun getName(): String
    fun getTypes(): Set<NotificationTypeChangeRequest>
}
