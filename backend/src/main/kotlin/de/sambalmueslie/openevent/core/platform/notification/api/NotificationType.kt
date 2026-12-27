package de.sambalmueslie.openevent.core.platform.notification.api

import de.sambalmueslie.openevent.common.BusinessObject

data class NotificationType(
    override val id: Long,
    val key: String,
    val name: String,
    val description: String,
    val enabled: Boolean
) : BusinessObject<Long>
