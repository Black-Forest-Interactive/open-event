package de.sambalmueslie.openevent.core.platform.notification.db

import de.sambalmueslie.openevent.common.PatchRequest
import de.sambalmueslie.openevent.common.Storage
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationType
import de.sambalmueslie.openevent.core.platform.notification.api.NotificationTypeChangeRequest

interface NotificationTypeStorage : Storage<Long, NotificationType, NotificationTypeChangeRequest> {
    fun findByKey(key: String): NotificationType?
    fun findByKeys(keys: Set<String>): List<NotificationType>
    fun setEnabled(id: Long, value: PatchRequest<Boolean>): NotificationType?
}
