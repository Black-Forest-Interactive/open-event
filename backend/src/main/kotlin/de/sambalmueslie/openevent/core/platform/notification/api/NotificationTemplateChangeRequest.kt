package de.sambalmueslie.openevent.core.platform.notification.api

import de.sambalmueslie.openevent.common.BusinessObjectChangeRequest

data class NotificationTemplateChangeRequest(
    val subject: String,
    val lang: String,
    val content: String,
    val plain: Boolean,
) : BusinessObjectChangeRequest
