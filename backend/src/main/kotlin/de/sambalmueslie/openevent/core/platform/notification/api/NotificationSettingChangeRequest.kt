package de.sambalmueslie.openevent.core.platform.notification.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class NotificationSettingChangeRequest(
    val name: String,
    val enabled: Boolean
) : BusinessObjectChangeRequest

